package com.tamillive.tv.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.data.repo.AspectMode
import com.tamillive.tv.data.repo.AppSettings
import com.tamillive.tv.data.repo.BufferMode
import com.tamillive.tv.player.PlayStatus
import com.tamillive.tv.player.PlayerUiState
import com.tamillive.tv.ui.MainViewModel
import com.tamillive.tv.ui.components.ChannelLogo
import com.tamillive.tv.ui.components.LiveBadge
import com.tamillive.tv.ui.components.copyText
import com.tamillive.tv.ui.components.openInExternalPlayer
import com.tamillive.tv.ui.components.shareChannel
import com.tamillive.tv.ui.theme.Brand
import kotlinx.coroutines.delay

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun PlayerScreen(vm: MainViewModel, pip: Boolean, onBack: () -> Unit, onEnterPip: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val settingsState by vm.settings.collectAsStateWithLifecycle()
    val settings = settingsState ?: AppSettings()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val moreChannels by vm.channels.collectAsStateWithLifecycle()
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var fullscreen by rememberSaveable { mutableStateOf(false) }
    val full = fullscreen || landscape || pip
    var controlsVisible by remember { mutableStateOf(true) }
    var showOptions by remember { mutableStateOf(false) }

    // tell the activity this screen is open (for auto picture-in-picture)
    DisposableEffect(Unit) {
        vm.player.playerScreenOpen = true
        onDispose { vm.player.playerScreenOpen = false }
    }

    // system bars + orientation
    DisposableEffect(full) {
        val window = activity?.window
        val ctrl = window?.let { WindowCompat.getInsetsController(it, view) }
        if (full) {
            ctrl?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            ctrl?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            ctrl?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { ctrl?.show(WindowInsetsCompat.Type.systemBars()) }
    }
    DisposableEffect(Unit) {
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    fun toggleFullscreen() {
        if (full) {
            fullscreen = false
            activity?.requestedOrientation =
                if (landscape) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            fullscreen = true
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    BackHandler(enabled = full && !pip) { toggleFullscreen() }

    // auto-hide the controls while playing
    LaunchedEffect(controlsVisible, ps.isPlaying) {
        if (controlsVisible && ps.isPlaying) { delay(3500); controlsVisible = false }
    }

    val channel = ps.channel
    val isFav = channel != null && favorites.any { it.url == channel.url }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            Modifier.fillMaxWidth().background(Color.Black)
                .then(if (full) Modifier.weight(1f) else Modifier.statusBarsPadding())
        ) {
            VideoSurface(
                vm = vm, ps = ps, settings = settings, full = full, pip = pip, controlsVisible = controlsVisible,
                isFav = isFav,
                onToggleControls = { controlsVisible = !controlsVisible },
                onBack = { if (full && !pip) toggleFullscreen() else onBack() },
                onFullscreen = ::toggleFullscreen,
                onOptions = { showOptions = true },
                onPip = onEnterPip
            )
        }

        if (!full && channel != null) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(140.dp),
                modifier = Modifier.weight(1f).navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                fullSpanItem("now") { NowPlayingCard(channel, ps, isFav, onFav = { vm.toggleFavorite(channel.copy(favorite = isFav)) }) }
                fullSpanItem("actions") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { ActionChip(Icons.Filled.Tune, "Stream options") { showOptions = true } }
                        item { ActionChip(Icons.Filled.Refresh, "Reload") { vm.player.reload() } }
                        item { ActionChip(Icons.Filled.ContentCopy, "Copy link") { copyText(context, channel.url) } }
                        item { ActionChip(Icons.Filled.OpenInNew, "Open in VLC") { openInExternalPlayer(context, channel) } }
                        item { ActionChip(Icons.Filled.Share, "Share") { shareChannel(context, channel) } }
                    }
                }
                val list = moreChannels.orEmpty()
                if (list.isNotEmpty()) {
                    fullSpanItem("more") { Text("More channels", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp)) }
                    channelItems(
                        list, channel.url,
                        ChannelActions(
                            onPlay = { vm.play(it) },
                            onMore = { vm.toggleFavorite(it) },
                            onToggleFavorite = { vm.toggleFavorite(it) }
                        )
                    )
                }
            }
        }
    }

    if (showOptions) StreamOptionsSheet(vm, ps, settings) { showOptions = false }
}

@Composable
private fun ActionChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    AssistChip(onClick = onClick, label = { Text(label) }, leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) }, shape = CircleShape)
}

@Composable
private fun NowPlayingCard(channel: ChannelEntity, ps: PlayerUiState, isFav: Boolean, onFav: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ChannelLogo(channel, Modifier.size(56.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(channel.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                LiveBadge()
            }
            Text(
                ps.message.ifBlank { "${channel.language} · ${channel.categories.first()}" },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2
            )
        }
        IconButton(onClick = onFav) {
            Icon(
                if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder, "Favorite",
                tint = if (isFav) Brand.Gold else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ------------------------------------------------------------------ video + overlay controls

@Composable
private fun VideoSurface(
    vm: MainViewModel, ps: PlayerUiState, settings: AppSettings, full: Boolean, pip: Boolean,
    controlsVisible: Boolean, isFav: Boolean,
    onToggleControls: () -> Unit, onBack: () -> Unit, onFullscreen: () -> Unit, onOptions: () -> Unit, onPip: () -> Unit
) {
    val controller = vm.player
    val sizeModifier = if (full) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f / 9f)
    Box(
        sizeModifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onToggleControls)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    keepScreenOn = true
                }
            },
            update = { v ->
                v.player = controller.player
                v.resizeMode = when (settings.aspect) {
                    AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
            },
            onRelease = { it.player = null }
        )

        if (ps.audioOnly) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Headphones, null, tint = Color.White, modifier = Modifier.size(48.dp))
                Text("Audio only", color = Color.White, style = MaterialTheme.typography.labelLarge)
            }
        }

        // connection / buffering spinner
        if (ps.status == PlayStatus.CONNECTING || ps.status == PlayStatus.BUFFERING) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
                if (!pip) Text(ps.message, color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
        }

        // nothing selected yet
        if (ps.channel == null) {
            Box(Modifier.fillMaxSize().background(Brand.heroDark), contentAlignment = Alignment.Center) {
                Text("Select a channel to watch", color = Color.White)
            }
        }

        // failed
        if (ps.status == PlayStatus.FAILED && !pip) {
            FailedOverlay(ps, onRetry = { controller.reload() }, onOptions = onOptions)
        }

        if (!pip) {
            AnimatedVisibility(
                visible = controlsVisible || ps.status == PlayStatus.FAILED || ps.status == PlayStatus.PAUSED,
                enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()
            ) {
                Box(Modifier.fillMaxSize()) {
                    // top bar
                    Row(
                        Modifier.fillMaxWidth().align(Alignment.TopCenter)
                            .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
                        Column(Modifier.weight(1f)) {
                            Text(ps.channel?.name.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (ps.playingHeight > 0) Text("${ps.playingHeight}p", color = Color(0xFFD0D4EA), style = MaterialTheme.typography.labelMedium)
                        }
                        LiveBadge(Modifier.padding(end = 4.dp))
                        IconButton(onClick = onPip) { Icon(Icons.Filled.PictureInPictureAlt, "Picture in picture", tint = Color.White) }
                        IconButton(onClick = onOptions) { Icon(Icons.Filled.Tune, "Stream options", tint = Color.White) }
                    }
                    // centre play / pause
                    if (ps.status != PlayStatus.CONNECTING && ps.status != PlayStatus.BUFFERING && ps.status != PlayStatus.FAILED && ps.channel != null) {
                        Box(
                            Modifier.align(Alignment.Center).size(64.dp).clip(CircleShape).background(Brand.gradient)
                                .clickable { controller.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (ps.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play / pause", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                    // bottom bar
                    Row(
                        Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { controller.setMuted(!ps.muted) }) {
                            Icon(if (ps.muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp, "Mute", tint = Color.White)
                        }
                        Box(Modifier.weight(1f))
                        Text(settings.aspect.label, color = Color.White, style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = {
                            val next = AspectMode.entries[(settings.aspect.ordinal + 1) % AspectMode.entries.size]
                            vm.setAspect(next)
                        }) { Icon(Icons.Filled.AspectRatio, "Video size", tint = Color.White) }
                        IconButton(onClick = onFullscreen) {
                            Icon(if (full) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen, "Full screen", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FailedOverlay(ps: PlayerUiState, onRetry: () -> Unit, onOptions: () -> Unit) {
    val context = LocalContext.current
    val channel = ps.channel ?: return
    Column(
        Modifier.fillMaxSize().background(Color(0xE6101220)).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("⚠ Cannot play this channel", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text(ps.message, color = Color(0xFFB9BFD8), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = onRetry) { Text("Retry") }
            OutlinedButton(onClick = { openInExternalPlayer(context, channel) }) { Text("Open in VLC", color = Color.White) }
            OutlinedButton(onClick = { copyText(context, channel.url) }) { Text("Copy link", color = Color.White) }
            if (ps.alternates.isNotEmpty()) OutlinedButton(onClick = onOptions) { Text("Other sources", color = Color.White) }
        }
    }
}

// ------------------------------------------------------------------ stream options

@Composable
private fun StreamOptionsSheet(vm: MainViewModel, ps: PlayerUiState, settings: AppSettings, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Stream options", style = MaterialTheme.typography.titleLarge)

            OptionGroup("Quality") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = settings.quality < 0, onClick = { vm.setQuality(-1) }, label = { Text("Auto") }, shape = CircleShape)
                    ps.qualities.forEach { h ->
                        FilterChip(selected = settings.quality == h, onClick = { vm.setQuality(h) }, label = { Text("${h}p") }, shape = CircleShape)
                    }
                }
                if (ps.qualities.size < 2) {
                    Hint("This channel offers a single quality.")
                } else if (ps.playingHeight > 0) {
                    Hint("Now playing ${ps.playingHeight}p")
                }
            }

            OptionGroup("Video size") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectMode.entries.forEach { a ->
                        FilterChip(selected = settings.aspect == a, onClick = { vm.setAspect(a) }, label = { Text(a.label) }, shape = CircleShape)
                    }
                }
            }

            OptionGroup("Buffering") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BufferMode.entries.forEach { b ->
                        FilterChip(selected = settings.buffer == b, onClick = { vm.setBuffer(b) }, label = { Text(b.label) }, shape = CircleShape)
                    }
                }
                Hint(settings.buffer.hint)
            }

            OptionGroup("Other sources") {
                val channel = ps.channel
                if (channel != null) SourceRow(channel.name, hostOf(channel.url), true) {}
                if (ps.alternates.isEmpty()) Hint("No other source found for this channel.")
                ps.alternates.forEach { alt ->
                    SourceRow(alt.name, hostOf(alt.url), false) { vm.play(alt); onDismiss() }
                }
            }

            OptionGroup("More") {
                ToggleRow("Audio only", "Saves data, plays sound without video", ps.audioOnly) { vm.player.setAudioOnly(it) }
                ToggleRow("Auto-switch stream", "Try another source if this one fails", settings.autoFallback) { vm.setAutoFallback(it) }
            }

            OptionGroup("Sleep timer") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 15 to "15 min", 30 to "30 min", 60 to "1 hour", 90 to "90 min").forEach { (m, t) ->
                        FilterChip(
                            selected = (m == 0 && ps.sleepAt == 0L),
                            onClick = { vm.player.setSleepTimer(m) },
                            label = { Text(t) }, shape = CircleShape
                        )
                    }
                }
                if (ps.sleepAt > 0) {
                    val mins = ((ps.sleepAt - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0) + 1
                    Hint("Stops playing in about $mins min")
                }
            }
        }
    }
}

private fun hostOf(url: String): String = runCatching { android.net.Uri.parse(url).host }.getOrNull() ?: url

@Composable
private fun OptionGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Hint(subtitle)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SourceRow(name: String, host: String, current: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(enabled = !current, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(host, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        if (current) Icon(Icons.Filled.Check, "Playing", tint = MaterialTheme.colorScheme.primary)
    }
}
