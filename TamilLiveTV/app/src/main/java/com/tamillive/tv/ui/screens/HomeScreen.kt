package com.tamillive.tv.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamillive.tv.data.local.ChannelEntity
import com.tamillive.tv.data.local.LanguageCount
import com.tamillive.tv.ui.MainViewModel
import com.tamillive.tv.ui.components.AppLogo
import com.tamillive.tv.ui.components.ChannelActionsSheet
import com.tamillive.tv.ui.components.CountPill
import com.tamillive.tv.ui.components.EmptyState
import com.tamillive.tv.ui.theme.Brand

private val GLYPHS = mapOf(
    "Tamil" to "த", "Hindi" to "हि", "Telugu" to "తె", "Malayalam" to "മ", "Kannada" to "ಕ", "Bengali" to "বা",
    "Marathi" to "म", "Gujarati" to "ગુ", "Punjabi" to "ਪੰ", "Urdu" to "اُ", "Nepali" to "ने", "Sinhala" to "සි",
    "English" to "En", "Arabic" to "ع", "Undefined" to "•••"
)
private val CAT_EMOJI = mapOf(
    "Movies" to "🎬", "Kids" to "🧸", "Animation" to "🎨", "News" to "📰", "Music" to "🎵", "Sports" to "⚽",
    "Entertainment" to "🎭", "Comedy" to "😂", "Documentary" to "🎞️", "Education" to "📚", "Religious" to "🙏",
    "Family" to "👪", "Lifestyle" to "🌿", "General" to "📺", "All" to "✨"
)

/** Shared brand header: logo + gradient title + optional trailing action. */
@Composable
fun BrandHeader(title: String, subtitle: String? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 0.dp, end = 0.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppLogo(46.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(brush = Brand.gradient))
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
fun HomeScreen(vm: MainViewModel, onOpenPlayer: () -> Unit) {
    val channels by vm.channels.collectAsStateWithLifecycle()
    val languages by vm.languages.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val category by vm.category.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    val ps by vm.player.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<ChannelEntity?>(null) }

    val actions = remember(vm) {
        ChannelActions(
            onPlay = { vm.play(it); onOpenPlayer() },
            onMore = { sheet = it },
            onToggleFavorite = { vm.toggleFavorite(it) }
        )
    }
    val currentUrl = ps.channel?.url

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        fullSpanItem("header") {
            Column {
                BrandHeader("Tamil Live TV", "உங்களுக்கான இலவச சேனல்கள்") {
                    val spin = rememberInfiniteTransition(label = "spin")
                    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "a")
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Filled.Refresh, "Refresh", modifier = Modifier.rotate(if (syncing) angle else 0f))
                    }
                }
            }
        }
        fullSpanItem("languages") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Languages", style = MaterialTheme.typography.titleMedium)
                    CountPill("${languages.size}")
                }
                LanguageRow(languages, language, vm::selectLanguage)
            }
        }
        fullSpanItem("categories") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.first }) { (name, n) ->
                    FilterChip(
                        selected = name == category,
                        onClick = { vm.selectCategory(name) },
                        label = { Text("${CAT_EMOJI[name] ?: "📺"} ${if (name == "Undefined") "Other" else name}  $n") },
                        shape = CircleShape
                    )
                }
            }
        }
        if (recent.isNotEmpty()) {
            fullSpanItem("recent_title") {
                Text("Continue watching", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            }
            fullSpanItem("recent") { ChannelRow(recent.take(10), currentUrl, actions) }
        }
        fullSpanItem("section") {
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${if (language == "Undefined") "Other" else language} Channels",
                    style = MaterialTheme.typography.titleMedium
                )
                CountPill("${channels?.size ?: 0}")
            }
        }
        val list = channels
        when {
            list == null -> fullSpanItem("loading") {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            list.isEmpty() -> fullSpanItem("empty") {
                if (syncing) Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                else EmptyState("📡", "No channels yet", "Pull the latest list with the refresh button, or add your own link in Settings.")
            }
            else -> channelItems(list, currentUrl, actions)
        }
    }

    sheet?.let { ch ->
        ChannelActionsSheet(
            channel = ch,
            onDismiss = { sheet = null },
            onPlay = { actions.onPlay(ch) },
            onToggleFavorite = { vm.toggleFavorite(ch) },
            onDelete = { vm.delete(ch) }
        )
    }
}

@Composable
private fun LanguageRow(languages: List<LanguageCount>, selected: String, onSelect: (String) -> Unit) {
    val ordered = remember(languages) {
        languages.sortedWith(compareBy<LanguageCount> { it.language != "Tamil" }.thenBy { it.language == "Undefined" }.thenByDescending { it.count })
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(ordered, key = { it.language }) { l ->
            val sel = l.language == selected
            val hue = l.language.fold(0) { h, ch -> (h * 31 + ch.code) % 360 }
            val grad = Brush.linearGradient(listOf(Color.hsv(hue.toFloat(), 0.62f, 0.95f), Color.hsv(((hue + 45) % 360).toFloat(), 0.7f, 0.82f)))
            Column(
                Modifier.width(84.dp).clip(RoundedCornerShape(20.dp))
                    .then(if (sel) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier)
                    .clickable { onSelect(l.language) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(grad)
                        .then(if (sel) Modifier.border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Text(GLYPHS[l.language] ?: l.language.take(2), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
                }
                Text(
                    if (l.language == "Undefined") "Other" else l.language,
                    style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                )
                Text("${l.count}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
