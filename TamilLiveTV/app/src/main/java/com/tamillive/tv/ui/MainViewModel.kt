package com.tamillive.tv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tamillive.tv.AppContainer
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.data.local.LanguageCount
import com.tamillive.tv.data.local.PlaylistEntity
import com.tamillive.tv.data.repo.AppSettings
import com.tamillive.tv.data.repo.AspectMode
import com.tamillive.tv.data.repo.BufferMode
import com.tamillive.tv.data.repo.SettingsRepository
import com.tamillive.tv.data.repo.SettingsRepository.Keys
import com.tamillive.tv.data.repo.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(private val c: AppContainer) : ViewModel() {
    private val repo = c.repository
    private val dao = repo.dao
    val player = c.player

    val settings: StateFlow<AppSettings?> = c.settings.settings
        .map<AppSettings, AppSettings?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val appSettings = c.settings.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    // ---------------------------------------------------------------- browse state
    private val _language = MutableStateFlow<String?>(null)
    val language: StateFlow<String> = combine(_language, appSettings) { picked, s -> picked ?: s.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "Tamil")

    private val _category = MutableStateFlow("All")
    val category: StateFlow<String> = _category

    val languages: StateFlow<List<LanguageCount>> = dao.observeLanguages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val languageChannels: Flow<List<ChannelEntity>> =
        combine(language, appSettings.map { it.hideDead }.distinctUntilChanged()) { l, h -> l to h }
            .flatMapLatest { (l, h) -> dao.observeByLanguage(l, h) }

    /** Categories of the current language with channel counts. */
    val categories: StateFlow<List<Pair<String, Int>>> = languageChannels.map { list ->
        val counts = HashMap<String, Int>()
        list.forEach { ch -> ch.categories.forEach { counts[it] = (counts[it] ?: 0) + 1 } }
        val first = listOf("Movies", "Kids")
        val head = listOf("All" to list.size) + first.map { it to (counts[it] ?: 0) }
        val rest = counts.filterKeys { it !in first }.entries
            .sortedWith(compareBy<Map.Entry<String, Int>> { it.key == "Undefined" }.thenByDescending { it.value })
            .map { it.key to it.value }
        head + rest
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val channels: StateFlow<List<ChannelEntity>?> = combine(languageChannels, category) { list, cat ->
        if (cat == "All") list else list.filter { cat in it.categories }
    }.map<List<ChannelEntity>, List<ChannelEntity>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val favorites: StateFlow<List<ChannelEntity>> = dao.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recent: StateFlow<List<ChannelEntity>> = dao.observeRecent(20)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---------------------------------------------------------------- search
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    val searchResults: StateFlow<List<ChannelEntity>> =
        combine(_query.debounce(200).distinctUntilChanged(), appSettings.map { it.hideDead }.distinctUntilChanged()) { q, h -> q.trim() to h }
            .flatMapLatest { (q, h) -> if (q.length < 2) kotlinx.coroutines.flow.flowOf(emptyList<ChannelEntity>()) else dao.search(q, h) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---------------------------------------------------------------- misc state
    val playlists: StateFlow<List<PlaylistEntity>> = repo.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val deadCount = dao.observeDeadCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val deletedCount = dao.observeDeletedCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing

    /** (checked, total) while a link check is running. */
    private val _checkProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val checkProgress: StateFlow<Pair<Int, Int>?> = _checkProgress
    private var checkJob: Job? = null

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private fun say(msg: String) { _messages.trySend(msg) }

    init {
        viewModelScope.launch {
            val s = c.settings.settings.first()
            val empty = dao.countLanguage("Tamil") == 0
            val stale = System.currentTimeMillis() - s.lastSyncAt > 12 * 3600_000L
            if (empty || stale) refresh(silent = !empty)
            if (s.resumeLast && s.lastChannel.isNotBlank() && player.state.value.channel == null) {
                dao.getByUrl(s.lastChannel)?.let { player.play(it) }
            }
        }
    }

    // ---------------------------------------------------------------- actions
    fun selectLanguage(name: String) {
        _language.value = name
        _category.value = "All"
    }

    fun selectCategory(name: String) { _category.value = name }
    fun setQuery(q: String) { _query.value = q }

    fun play(ch: ChannelEntity) = player.play(ch)

    fun toggleFavorite(ch: ChannelEntity) = viewModelScope.launch {
        repo.toggleFavorite(ch)
        say(if (!ch.favorite) "⭐ Added to favorites" else "Removed from favorites")
    }

    fun delete(ch: ChannelEntity) = viewModelScope.launch {
        if (player.state.value.channel?.url == ch.url) player.stop()
        repo.delete(ch)
        say("🗑 Channel removed")
    }

    fun refresh(silent: Boolean = false) = viewModelScope.launch {
        if (_syncing.value) return@launch
        _syncing.value = true
        val r = repo.syncTamil()
        repo.syncEnabledPlaylists()
        _syncing.value = false
        if (r.isSuccess) {
            c.settings.set(Keys.LAST_SYNC, System.currentTimeMillis())
            if (!silent) say("${r.getOrDefault(0)} channels updated")
        } else if (!silent) say("Could not update the channel list. Check your internet.")
    }

    fun loadAllLanguages() = viewModelScope.launch {
        if (_syncing.value) return@launch
        _syncing.value = true
        say("Loading all languages… this can take a minute")
        val r = repo.syncAllLanguages()
        _syncing.value = false
        say(if (r.isSuccess) "${r.getOrDefault(0)} channels loaded from all languages" else "Could not load all languages")
    }

    fun addPlaylist(name: String, url: String) = viewModelScope.launch {
        _syncing.value = true
        val r = repo.addPlaylist(name, url)
        _syncing.value = false
        say(if (r.isSuccess) "Playlist added: ${r.getOrDefault(0)} channels" else "Could not read that playlist link")
    }

    fun setPlaylistEnabled(p: PlaylistEntity, on: Boolean) = viewModelScope.launch { repo.setPlaylistEnabled(p, on) }
    fun removePlaylist(p: PlaylistEntity) = viewModelScope.launch { repo.removePlaylist(p); say("Playlist removed") }

    fun addCustomChannel(name: String, url: String, logo: String, category: String, language: String) =
        viewModelScope.launch {
            repo.addCustom(name, url, logo, category, language)
            say("Channel added")
        }

    fun clearFavorites() = viewModelScope.launch { dao.clearFavorites(); say("Favorites cleared") }
    fun clearHistory() = viewModelScope.launch { dao.clearHistory(); say("History cleared") }
    fun restoreDeleted() = viewModelScope.launch { dao.restoreDeleted(); say("Deleted channels restored") }
    fun showHidden() = viewModelScope.launch { dao.clearDeadFlags(); say("Hidden channels are visible again") }
    fun clearCache() = viewModelScope.launch {
        dao.clearCache()
        say("Cache cleared")
        refresh(silent = true)
    }

    fun checkLinks() {
        if (checkJob?.isActive == true) { checkJob?.cancel(); _checkProgress.value = null; say("Link check stopped"); return }
        checkJob = viewModelScope.launch {
            val list = dao.getForCheck(language.value)
            if (list.isEmpty()) return@launch
            var done = 0
            var bad = 0
            _checkProgress.value = 0 to list.size
            val gate = Semaphore(8)
            coroutineScope {
                list.map { ch ->
                    async {
                        gate.withPermit {
                            val ok = c.linkChecker.isAlive(ch)
                            dao.setDead(ch.url, !ok, System.currentTimeMillis())
                            synchronized(this@MainViewModel) { done++; if (!ok) bad++ }
                            _checkProgress.value = done to list.size
                        }
                    }
                }.awaitAll()
            }
            _checkProgress.value = null
            say("Checked ${list.size} channels • $bad not working")
        }
    }

    // settings
    fun setTheme(t: ThemeMode) = viewModelScope.launch { c.settings.setEnum(Keys.THEME, t) }
    fun setDefaultLanguage(l: String) = viewModelScope.launch { c.settings.set(Keys.LANGUAGE, l) }
    fun setResumeLast(v: Boolean) = viewModelScope.launch { c.settings.set(Keys.RESUME, v) }
    fun setHideDead(v: Boolean) = viewModelScope.launch { c.settings.set(Keys.HIDE_DEAD, v) }
    fun setQuality(h: Int) = viewModelScope.launch { c.settings.set(Keys.QUALITY, h) }
    fun setAspect(a: AspectMode) = viewModelScope.launch { c.settings.setEnum(Keys.ASPECT, a) }
    fun setBuffer(b: BufferMode) = viewModelScope.launch { c.settings.setEnum(Keys.BUFFER, b) }
    fun setAutoFallback(v: Boolean) = viewModelScope.launch { c.settings.set(Keys.AUTO_FALLBACK, v) }
}
