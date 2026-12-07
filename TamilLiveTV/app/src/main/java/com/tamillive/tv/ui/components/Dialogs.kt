package com.tamillive.tv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tamillive.tv.ui.theme.Brand
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Dialog with an open (scale + fade in) and exit (scale + fade out) animation. */
@Composable
fun AnimatedDialog(onDismiss: () -> Unit, content: @Composable (close: () -> Unit) -> Unit) {
    var show by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { show = true }
    val close: () -> Unit = {
        scope.launch { show = false; delay(260); onDismiss() }
        Unit
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AnimatedVisibility(
            visible = show,
            enter = scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), initialScale = 0.7f) + fadeIn(tween(200)),
            exit = scaleOut(tween(220), targetScale = 0.8f) + fadeOut(tween(220))
        ) { content(close) }
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    AnimatedDialog(onDismiss) { close ->
        Surface(
            modifier = Modifier.padding(28.dp).fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Box {
                IconButton(onClick = close, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
                Column(
                    Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLogo(104.dp)
                    Text("ABOUT US", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("VK Android Developers", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Text("Tamil Live TV · Version 2.0", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Thank you for using our app.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    Button(onClick = close, modifier = Modifier.padding(top = 8.dp)) { Text("Close") }
                }
            }
        }
    }
}

/** Full screen thank-you shown before the app closes. */
@Composable
fun GoodbyeOverlay(visible: Boolean) {
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(350)), exit = fadeOut(tween(250))) {
        Box(Modifier.fillMaxSize().background(Brand.heroDark), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppLogo(128.dp)
                Text("நன்றி! மீண்டும் வருக!", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("Thank you, visit again", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB9BFD8))
            }
        }
    }
}
