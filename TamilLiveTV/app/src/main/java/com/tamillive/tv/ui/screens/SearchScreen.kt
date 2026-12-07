package com.tamillive.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.ui.MainViewModel
import com.tamillive.tv.ui.components.ChannelActionsSheet
import com.tamillive.tv.ui.components.CountPill
import com.tamillive.tv.ui.components.EmptyState

@Composable
fun SearchScreen(vm: MainViewModel, onOpenPlayer: () -> Unit) {
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.searchResults.collectAsStateWithLifecycle()
    val ps by vm.player.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    var sheet by remember { mutableStateOf<ChannelEntity?>(null) }
    val actions = remember(vm) {
        ChannelActions(onPlay = { vm.play(it); onOpenPlayer() }, onMore = { sheet = it }, onToggleFavorite = { vm.toggleFavorite(it) })
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        fullSpanItem("search") {
            OutlinedTextField(
                value = query,
                onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp),
                placeholder = { Text("Search channels, categories, languages…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Filled.Close, "Clear") }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })
            )
        }
        when {
            query.trim().length < 2 -> fullSpanItem("hint") {
                androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Popular searches", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("News", "Movies", "Music", "Kids", "Sports", "Comedy", "Devotional", "Sun", "Vijay", "Zee").forEach { s ->
                            AssistChip(onClick = { vm.setQuery(s) }, label = { Text(s) }, shape = CircleShape)
                        }
                    }
                }
            }
            results.isEmpty() -> fullSpanItem("none") { EmptyState("🔎", "No channels found", "Try another name or category.") }
            else -> {
                fullSpanItem("count") { CountPill("${results.size} results") }
                channelItems(results, ps.channel?.url, actions)
            }
        }
    }

    sheet?.let { ch ->
        ChannelActionsSheet(
            channel = ch, onDismiss = { sheet = null },
            onPlay = { actions.onPlay(ch) }, onToggleFavorite = { vm.toggleFavorite(ch) }, onDelete = { vm.delete(ch) }
        )
    }
}
