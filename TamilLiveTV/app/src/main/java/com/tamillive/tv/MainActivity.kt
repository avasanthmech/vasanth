package com.tamillive.tv

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tamillive.tv.data.repo.ThemeMode
import com.tamillive.tv.ui.MainViewModel
import com.tamillive.tv.ui.nav.AppRoot
import com.tamillive.tv.ui.theme.TamilTvTheme

class MainActivity : ComponentActivity() {
    private var inPip by mutableStateOf(false)
    private val container get() = (application as TamilTvApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val c = container
        setContent {
            val vm: MainViewModel = viewModel(factory = viewModelFactory { initializer { MainViewModel(c) } })
            val settings by vm.settings.collectAsStateWithLifecycle()
            TamilTvTheme(settings?.theme ?: ThemeMode.DARK) {
                AppRoot(vm = vm, pip = inPip, onEnterPip = ::enterPip, onExit = { finishAndRemoveTask() })
            }
        }
    }

    private fun enterPip() {
        runCatching {
            enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
        }
    }

    /** Pressing Home while a channel is playing in the player screen keeps it visible in a small window. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val p = container.player
        if (p.playerScreenOpen && p.state.value.isPlaying && !p.state.value.audioOnly) enterPip()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPip = isInPictureInPictureMode
    }

    override fun onStart() {
        super.onStart()
        container.player.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        // Pause when the app leaves the screen, except audio-only mode (keeps listening).
        if (!isInPictureInPictureMode && !isChangingConfigurations) {
            container.player.onAppBackground(keepPlaying = container.player.state.value.audioOnly)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) container.player.stop()
    }
}
