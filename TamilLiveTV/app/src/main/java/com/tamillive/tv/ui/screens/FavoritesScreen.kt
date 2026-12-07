package com.tamillive.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.ui.MainViewModel
import com.tamillive.tv.ui.components.ChannelActionsSheet
import com.tamillive.tv.ui.components.CountPill
import com.tamillive.tv.ui.components.EmptyState

@Composable
fun FavoritesScreen(vm: MainViewModel, onOpenPlayer: () -> Unit) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val ps by vm.player.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<ChannelEntity?>(null) }
    val actions = remember(vm) {
        ChannelActions(onPlay = { vm.play(it); onOpenPlayer() }, onMore = { sheet = it }, onToggleFavorite = { vm.toggleFavorite(it) })
    }
    val currentUrl = ps.channel?.url

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        fullSpanItem("header") { BrandHeader("Favorites", "Your saved channels") }
        fullSpanItem("favtitle") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("⭐ Favorite channels", style = MaterialTheme.typography.titleMedium)
                CountPill("${favorites.size}")
            }
        }
        if (favorites.isEmpty()) {
            fullSpanItem("favempty") { EmptyState("⭐", "No favorites yet", "Tap the star on any channel to keep it here.") }
        } else channelItems(favorites, currentUrl, actions)

        if (recent.isNotEmpty()) {
            fullSpanItem("recenttitle") {
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🕘 Recently watched", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    CountPill("${recent.size}")
                    IconButton(onClick = { vm.clearHistory() }) { Icon(Icons.Filled.DeleteSweep, "Clear history") }
                }
            }
            fullSpanItem("recentrow") { ChannelRow(recent, currentUrl, actions) }
        }
    }

    sheet?.let { ch ->
        ChannelActionsSheet(
            channel = ch, onDismiss = { sheet = null },
            onPlay = { actions.onPlay(ch) }, onToggleFavorite = { vm.toggleFavorite(ch) }, onDelete = { vm.delete(ch) }
        )
    }
}
