package com.tamillive.tv.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.ui.theme.Brand

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChannelCard(
    channel: ChannelEntity,
    playing: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (playing) Modifier.border(2.dp, Brand.gradient, shape) else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                ChannelLogo(channel, Modifier.fillMaxWidth().aspectRatio(1.6f))
                if (playing) {
                    Row(
                        Modifier.align(Alignment.TopStart).padding(6.dp).clip(CircleShape)
                            .background(Brand.Live).padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Equalizer(color = Color.White)
                        Text("PLAYING", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd).size(34.dp)
                ) {
                    Icon(
                        if (channel.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (channel.favorite) Brand.Gold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (channel.dead) {
                    Icon(
                        Icons.Filled.Warning, contentDescription = "Failed last time",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(16.dp)
                    )
                }
            }
            Text(
                channel.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
            )
        }
    }
}
