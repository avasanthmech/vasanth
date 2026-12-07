package com.tamillive.tv.data.repo

import com.tamillive.tv.data.local.ChannelDao
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.data.local.PlaylistDao
import com.tamillive.tv.data.local.PlaylistEntity
import com.tamillive.tv.data.local.SOURCE_CUSTOM
import com.tamillive.tv.data.local.SOURCE_IPTV
import com.tamillive.tv.data.local.SOURCE_PLAYLIST
import com.tamillive.tv.data.remote.M3uParser
import com.tamillive.tv.data.remote.ParsedChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** The TV links (playlists) the app loads. Everything else is native UI. */
object TvLinks {
    const val TAMIL = "https://iptv-org.github.io/iptv/languages/tam.m3u"
    const val ALL_LANGUAGES = "https://iptv-org.github.io/iptv/index.language.m3u"
    const val ALL_CATEGORIES = "https://iptv-org.github.io/iptv/index.m3u"
}

class ChannelRepository(
    val dao: ChannelDao,
    private val playlistDao: PlaylistDao,
    private val http: OkHttpClient
) {
    val playlists = playlistDao.observeAll()

    private suspend fun fetchText(url: String): String = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(url).header("Cache-Control", "no-cache").build()).execute().use { r ->
            if (!r.isSuccessful) error("HTTP ${r.code}")
            r.body?.string() ?: error("Empty response")
        }
    }

    private fun ParsedChannel.toEntity(language: String, category: String, source: String) = ChannelEntity(
        url = url, name = name, logo = logo, category = category, language = language,
        userAgent = userAgent, referrer = referrer, source = source
    )

    /** Main Tamil playlist (category = group-title). */
    suspend fun syncTamil(): Result<Int> = runCatching {
        val parsed = withContext(Dispatchers.Default) { M3uParser.parse(fetchText(TvLinks.TAMIL)) }
        dao.upsertAll(parsed.map { it.toEntity("Tamil", it.group, SOURCE_IPTV) })
        parsed.size
    }

    /** Every language in the world (language = group-title, category from the category index). */
    suspend fun syncAllLanguages(): Result<Int> = runCatching {
        val byLang = withContext(Dispatchers.Default) { M3uParser.parse(fetchText(TvLinks.ALL_LANGUAGES)) }
        val cats: Map<String, String> = runCatching {
            withContext(Dispatchers.Default) {
                M3uParser.parse(fetchText(TvLinks.ALL_CATEGORIES)).associate { it.url to it.group }
            }
        }.getOrDefault(emptyMap())
        val entities = byLang.map { it.toEntity(it.group.ifBlank { "Undefined" }, cats[it.url] ?: "Undefined", SOURCE_IPTV) }
        entities.chunked(500).forEach { dao.upsertAll(it) }
        entities.size
    }

    suspend fun syncPlaylist(p: PlaylistEntity): Result<Int> = runCatching {
        val parsed = withContext(Dispatchers.Default) { M3uParser.parse(fetchText(p.url)) }
        dao.upsertAll(parsed.map { it.toEntity("Tamil", it.group, "$SOURCE_PLAYLIST:${p.id}") })
        playlistDao.update(p.copy(lastSyncedAt = System.currentTimeMillis(), channelCount = parsed.size))
        parsed.size
    }

    suspend fun syncEnabledPlaylists() {
        playlistDao.getEnabled().forEach { syncPlaylist(it) }
    }

    suspend fun addPlaylist(name: String, url: String): Result<Int> {
        val id = playlistDao.insert(PlaylistEntity(name = name.ifBlank { "My playlist" }, url = url.trim()))
        return syncPlaylist(PlaylistEntity(id = id, name = name.ifBlank { "My playlist" }, url = url.trim()))
    }

    suspend fun setPlaylistEnabled(p: PlaylistEntity, enabled: Boolean) = playlistDao.update(p.copy(enabled = enabled))

    suspend fun removePlaylist(p: PlaylistEntity) {
        playlistDao.delete(p)
        dao.deleteBySource("$SOURCE_PLAYLIST:${p.id}")
    }

    suspend fun addCustom(name: String, url: String, logo: String, category: String, language: String) {
        dao.upsert(
            ChannelEntity(
                url = url.trim(), name = name.trim(), logo = logo.trim(),
                category = category.trim().ifBlank { "My Channels" },
                language = language.trim().ifBlank { "Tamil" }, source = SOURCE_CUSTOM
            )
        )
    }

    suspend fun toggleFavorite(c: ChannelEntity) = dao.setFavorite(c.url, !c.favorite)

    /** Custom channels are removed for good; downloaded ones are hidden so a refresh will not bring them back. */
    suspend fun delete(c: ChannelEntity) {
        if (c.source == SOURCE_CUSTOM) dao.deleteCustom(c.url) else dao.setDeleted(c.url, true)
    }

    suspend fun markWatched(url: String) = dao.markWatched(url, System.currentTimeMillis())

    /** Other streams of the same channel (same name without quality tags). */
    suspend fun alternatesFor(c: ChannelEntity): List<ChannelEntity> {
        val base = c.baseName
        if (base.length < 2) return emptyList()
        return dao.findByNamePart(base).filter { it.baseName == base && it.url != c.url }
    }
}
