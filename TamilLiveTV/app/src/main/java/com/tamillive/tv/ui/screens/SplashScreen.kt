package com.tamillive.tv.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.tamillive.tv.ui.components.AppLogo
import com.tamillive.tv.ui.theme.Brand
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val scale = remember { Animatable(0.55f) }
    val alpha = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            async { scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
            async { alpha.animateTo(1f, tween(500)) }
            async { delay(450); text.animateTo(1f, tween(600)) }
            async { progress.animateTo(1f, tween(2200)) }
        }
        delay(250)
        onDone()
    }

    Box(Modifier.fillMaxSize().background(Brand.heroDark), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppLogo(
                150.dp,
                Modifier.scale(scale.value).graphicsLayer { this.alpha = alpha.value }
            )
            Text(
                "உங்களுக்கான இலவச சேனல்கள்",
                style = MaterialTheme.typography.titleLarge, color = Color.White,
                modifier = Modifier.graphicsLayer { this.alpha = text.value }.padding(top = 12.dp)
            )
            Text(
                "Tamil Live TV · Free channels for you",
                style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB9BFD8),
                modifier = Modifier.graphicsLayer { this.alpha = text.value }
            )
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier.padding(top = 20.dp).width(120.dp).clip(CircleShape),
                color = Brand.Pink, trackColor = Color(0x33FFFFFF)
            )
        }
    }
}
