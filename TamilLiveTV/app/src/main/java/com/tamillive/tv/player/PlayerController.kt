package com.tamillive.tv.player

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.datasource.DefaultHttpDataSource
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.data.repo.AppSettings
import com.tamillive.tv.data.repo.BufferMode
import com.tamillive.tv.data.repo.ChannelRepository
import com.tamillive.tv.data.repo.LinkChecker
import com.tamillive.tv.data.repo.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PlayStatus { IDLE, CONNECTING, BUFFERING, PLAYING, PAUSED, FAILED }

data class PlayerUiState(
    val channel: ChannelEntity? = null,
    val status: PlayStatus = PlayStatus.IDLE,
    val message: String = "",
    /** Video heights offered by the current stream, high to low. */
    val qualities: List<Int> = emptyList(),
    val playingHeight: Int = 0,
    val isPlaying: Boolean = false,
    val muted: Boolean = false,
    val audioOnly: Boolean = false,
    val alternates: List<ChannelEntity> = emptyList(),
    val sleepAt: Long = 0L
)

/**
 * One ExoPlayer shared by the whole app. Handles HLS/DASH playback, per-channel headers,
 * automatic reconnects, fallback to alternate streams, quality cap, buffer modes,
 * audio-only and sleep timer.
 */
class PlayerController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val repo: ChannelRepository,
    private val settingsRepo: SettingsRepository
) {
    // must be declared before `player`, which registers it while being created
    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                when (playbackState) {
                    Player.STATE_BUFFERING -> if (it.status == PlayStatus.FAILED) it else it.copy(status = PlayStatus.BUFFERING, message = "Buffering…")
                    Player.STATE_READY -> it.copy(
                        status = if (player.playWhenReady) PlayStatus.PLAYING else PlayStatus.PAUSED,
                        message = if (it.playingHeight > 0) "Live • ${it.playingHeight}p" else "Live"
                    )
                    else -> it
                }
            }
            if (playbackState == Player.STATE_READY) retries = 0
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update {
                it.copy(
                    isPlaying = isPlaying,
                    status = when {
                        isPlaying -> PlayStatus.PLAYING
                        it.status == PlayStatus.PLAYING -> PlayStatus.PAUSED
                        else -> it.status
                    }
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                player.seekToDefaultPosition(); player.prepare(); return
            }
            if (retries < 2) {
                retries++
                _state.update { it.copy(status = PlayStatus.CONNECTING, message = "Reconnecting… ($retries/2)") }
                scope.launch { delay(1200); player.prepare(); player.play() }
            } else {
                failAll()
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            val heights = tracks.groups
                .filter { it.type == C.TRACK_TYPE_VIDEO }
                .flatMap { g -> (0 until g.length).map { g.getTrackFormat(it).height } }
                .filter { it > 0 }
                .distinct()
                .sortedDescending()
            _state.update { it.copy(qualities = heights) }
            applyTrackParams()
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.update {
                it.copy(
                    playingHeight = videoSize.height,
                    message = if (it.status == PlayStatus.PLAYING && videoSize.height > 0) "Live • ${videoSize.height}p" else it.message
                )
            }
        }
    }

    var player: ExoPlayer by mutableStateOf(createPlayer(BufferMode.BALANCED))
        private set

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state

    private var settings = AppSettings()
    private var tried = mutableSetOf<String>()
    private var retries = 0
    private var sleepJob: Job? = null
    private var resumeAfterBackground = false

    /** True while the player screen is on top (used for auto picture-in-picture). */
    @Volatile var playerScreenOpen = false

    init {
        scope.launch {
            settingsRepo.settings.distinctUntilChanged().collect { s ->
                val old = settings
                settings = s
                if (old.buffer != s.buffer) rebuildPlayer(s.buffer)
                applyTrackParams()
            }
        }
    }

    // ---------------------------------------------------------------- public API

    fun play(channel: ChannelEntity, auto: Boolean = false) {
        if (!auto) tried.clear()
        tried += channel.url
        retries = 0
        _state.update {
            it.copy(
                channel = channel, status = PlayStatus.CONNECTING, message = "Connecting to channel…",
                qualities = emptyList(), playingHeight = 0, isPlaying = false,
                alternates = if (auto) it.alternates else emptyList()
            )
        }
        start(channel)
        scope.launch {
            repo.markWatched(channel.url)
            settingsRepo.set(SettingsRepository.Keys.LAST_CHANNEL, channel.url)
            if (!auto) {
                val alts = repo.alternatesFor(channel)
                _state.update { if (it.channel?.url == channel.url || auto) it.copy(alternates = alts) else it }
            }
        }
    }

    fun reload() {
        val c = _state.value.channel ?: return
        play(c)
    }

    fun togglePlayPause() {
        if (_state.value.status == PlayStatus.FAILED) { reload(); return }
        if (player.isPlaying || player.playWhenReady) player.pause() else {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.seekToDefaultPosition()
            player.play()
        }
    }

    fun stop() {
        player.stop()
        player.clearMediaItems()
        sleepJob?.cancel()
        _state.value = PlayerUiState(muted = _state.value.muted)
    }

    fun setMuted(muted: Boolean) {
        player.volume = if (muted) 0f else 1f
        _state.update { it.copy(muted = muted) }
    }

    fun setAudioOnly(on: Boolean) {
        _state.update { it.copy(audioOnly = on) }
        applyTrackParams()
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) { _state.update { it.copy(sleepAt = 0L) }; return }
        val at = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepAt = at) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            player.pause()
            _state.update { it.copy(sleepAt = 0L, message = "Sleep timer ended") }
        }
    }

    fun onAppBackground(keepPlaying: Boolean) {
        if (keepPlaying) return
        resumeAfterBackground = player.playWhenReady
        player.pause()
    }

    fun onAppForeground() {
        if (resumeAfterBackground) { player.play(); resumeAfterBackground = false }
    }

    // ---------------------------------------------------------------- internals

    private fun createPlayer(mode: BufferMode): ExoPlayer {
        val (min, max, play, rebuffer) = when (mode) {
            BufferMode.FAST -> listOf(3_000, 10_000, 1_000, 2_000)
            BufferMode.BALANCED -> listOf(15_000, 30_000, 2_500, 5_000)
            BufferMode.STABLE -> listOf(30_000, 60_000, 5_000, 10_000)
        }
        val load = DefaultLoadControl.Builder().setBufferDurationsMs(min, max, play, rebuffer).build()
        val audio = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        return ExoPlayer.Builder(context)
            .setLoadControl(load)
            .setAudioAttributes(audio, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { it.addListener(listener) }
    }

    private fun rebuildPlayer(mode: BufferMode) {
        val old = player
        val channel = _state.value.channel
        val muted = _state.value.muted
        old.removeListener(listener)
        old.release()
        player = createPlayer(mode).also { it.volume = if (muted) 0f else 1f }
        applyTrackParams()
        if (channel != null && _state.value.status != PlayStatus.FAILED) start(channel)
    }

    private fun mimeFor(url: String): String? {
        val path = url.substringBefore('?').lowercase()
        return when {
            path.endsWith(".mpd") -> MimeTypes.APPLICATION_MPD
            listOf(".mp4", ".mkv", ".ts", ".flv", ".mp3", ".aac", ".webm").any { path.endsWith(it) } -> null
            else -> MimeTypes.APPLICATION_M3U8
        }
    }

    private fun start(c: ChannelEntity) {
        val headers = HashMap<String, String>()
        c.referrer?.takeIf { it.isNotBlank() }?.let { headers["Referer"] = it }
        val http = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)
            .setUserAgent(c.userAgent?.takeIf { it.isNotBlank() } ?: LinkChecker.DEFAULT_UA)
            .setDefaultRequestProperties(headers)
        val item = MediaItem.Builder().setUri(c.url).apply { mimeFor(c.url)?.let { setMimeType(it) } }.build()
        val source = DefaultMediaSourceFactory(http).createMediaSource(item)
        player.setMediaSource(source)
        player.prepare()
        player.playWhenReady = true
        applyTrackParams()
    }

    private fun applyTrackParams() {
        val p = player
        val b = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, _state.value.audioOnly)
            .clearVideoSizeConstraints()
        if (settings.quality > 0) {
            // keep only a stream of exactly this height if one exists, otherwise the closest lower one
            val avail = _state.value.qualities
            val target = if (avail.isEmpty() || settings.quality in avail) settings.quality
            else avail.filter { it <= settings.quality }.maxOrNull() ?: avail.min()
            b.setMaxVideoSize(Int.MAX_VALUE, target)
            if (avail.contains(target)) b.setMinVideoSize(0, target)
        }
        p.trackSelectionParameters = b.build()
    }

    private fun failAll() {
        val c = _state.value.channel ?: return
        scope.launch { repo.dao.setDead(c.url, true, System.currentTimeMillis()) }
        if (settings.autoFallback) {
            val alt = _state.value.alternates.firstOrNull { it.url !in tried }
            if (alt != null) {
                _state.update { it.copy(message = "Trying alternate stream…") }
                play(alt, auto = true)
                return
            }
        }
        player.stop()
        _state.update {
            it.copy(
                status = PlayStatus.FAILED, isPlaying = false,
                message = "This channel does not play inside the app. Open it in VLC / MX Player or try another source."
            )
        }
    }
}
