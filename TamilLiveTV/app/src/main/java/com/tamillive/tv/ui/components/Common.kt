package com.tamillive.tv.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.tamillive.tv.R
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.ui.theme.Brand

@Composable
fun AppLogo(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo),
        contentDescription = "VK Android TV",
        modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.22f))
    )
}

/** Channel logo with a gradient initial as fallback. */
@Composable
fun ChannelLogo(channel: ChannelEntity, modifier: Modifier = Modifier, corner: Dp = 14.dp) {
    val initial = channel.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "TV"
    val fallback: @Composable () -> Unit = {
        Box(
            Modifier.fillMaxSize().background(Brand.gradient),
            contentAlignment = Alignment.Center
        ) { Text(initial, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black) }
    }
    Box(
        modifier.clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (channel.logo.isBlank()) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))) { fallback() }
        } else {
            SubcomposeAsyncImage(
                model = channel.logo,
                contentDescription = channel.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(8.dp),
                loading = { Box(Modifier.fillMaxSize()) },
                error = { Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))) { fallback() } }
            )
        }
    }
}

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Row(
        modifier.clip(CircleShape).background(Brand.Live).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
        Box(Modifier.width(4.dp))
        Text("LIVE", color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

/** Little animated bars shown on the channel that is playing. */
@Composable
fun Equalizer(modifier: Modifier = Modifier, color: Color = Brand.Pink, playing: Boolean = true) {
    val t = rememberInfiniteTransition(label = "eq")
    val bars = listOf(0, 180, 360).map { delay ->
        val v by t.animateFloat(
            0.25f, 1f,
            infiniteRepeatable(tween(520, delayMillis = delay, easing = LinearEasing), RepeatMode.Reverse),
            label = "bar$delay"
        )
        if (playing) v else 0.3f
    }
    Row(modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        bars.forEach { h ->
            Box(Modifier.width(3.dp).height((14 * h).dp).clip(RoundedCornerShape(2.dp)).background(color))
        }
    }
}


@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun CountPill(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun EmptyState(emoji: String, title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(emoji, fontSize = 44.sp)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            body, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------- helpers (clipboard / intents)

fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Channel link", text))
    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
}

fun openInExternalPlayer(context: Context, channel: ChannelEntity) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(Uri.parse(channel.url), "video/*")
        putExtra("title", channel.name)
        channel.referrer?.let { putExtra("headers", arrayOf("Referer", it)) }
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Open with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(context, "No player app found", Toast.LENGTH_SHORT).show() }
}

fun shareChannel(context: Context, channel: ChannelEntity) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "${channel.name}\n${channel.url}")
    }
    context.startActivity(Intent.createChooser(intent, "Share channel").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
