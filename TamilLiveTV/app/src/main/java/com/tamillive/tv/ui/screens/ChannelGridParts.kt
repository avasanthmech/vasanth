package com.tamillive.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.ui.components.ChannelCard

/** Callbacks shared by every screen that lists channels. */
class ChannelActions(
    val onPlay: (ChannelEntity) -> Unit,
    val onMore: (ChannelEntity) -> Unit,
    val onToggleFavorite: (ChannelEntity) -> Unit
)

fun LazyGridScope.fullSpanItem(key: Any? = null, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

fun LazyGridScope.channelItems(list: List<ChannelEntity>, currentUrl: String?, actions: ChannelActions) {
    items(list, key = { it.url }) { ch ->
        ChannelCard(
            channel = ch,
            playing = ch.url == currentUrl,
            onClick = { actions.onPlay(ch) },
            onLongClick = { actions.onMore(ch) },
            onToggleFavorite = { actions.onToggleFavorite(ch) }
        )
    }
}

@Composable
fun ChannelRow(list: List<ChannelEntity>, currentUrl: String?, actions: ChannelActions) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 0.dp)) {
        items(list, key = { it.url }) { ch ->
            ChannelCard(
                channel = ch,
                playing = ch.url == currentUrl,
                onClick = { actions.onPlay(ch) },
                onLongClick = { actions.onMore(ch) },
                onToggleFavorite = { actions.onToggleFavorite(ch) },
                modifier = Modifier.width(150.dp)
            )
        }
    }
}
