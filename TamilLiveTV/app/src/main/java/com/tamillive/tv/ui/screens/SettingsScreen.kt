package com.tamillive.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamillive.tv.data.local.PlaylistEntity
import com.tamillive.tv.data.repo.AspectMode
import com.tamillive.tv.data.repo.BufferMode
import com.tamillive.tv.data.repo.ThemeMode
import androidx.compose.foundation.text.KeyboardOptions
import com.tamillive.tv.ui.MainViewModel
import com.tamillive.tv.ui.components.AboutDialog

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val settings = s ?: return
    val languages by vm.languages.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    val progress by vm.checkProgress.collectAsStateWithLifecycle()
    val deadCount by vm.deadCount.collectAsStateWithLifecycle()
    val deletedCount by vm.deletedCount.collectAsStateWithLifecycle()

    var showAbout by remember { mutableStateOf(false) }
    var showAddPlaylist by remember { mutableStateOf(false) }
    var showAddChannel by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { BrandHeader("Settings", "Make the app yours") }

        item {
            SettingsCard("Appearance") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = settings.theme == m, onClick = { vm.setTheme(m) },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size)
                        ) { Text(m.label) }
                    }
                }
            }
        }

        item {
            SettingsCard("Browse") {
                LanguageDropdown(settings.language, languages.map { it.language }, vm::setDefaultLanguage)
                SwitchRow("Resume last channel on start", "Opens the channel you watched last", settings.resumeLast, vm::setResumeLast)
                SwitchRow("Hide channels that failed", "Channels that did not play are hidden from lists", settings.hideDead, vm::setHideDead)
            }
        }

        item {
            SettingsCard("Stream options (defaults)") {
                Label("Video quality")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-1 to "Auto", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p", 240 to "240p", 144 to "144p").forEach { (h, t) ->
                        FilterChip(selected = settings.quality == h, onClick = { vm.setQuality(h) }, label = { Text(t) }, shape = CircleShape)
                    }
                }
                Label("Video size")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    AspectMode.entries.forEachIndexed { i, a ->
                        SegmentedButton(
                            selected = settings.aspect == a, onClick = { vm.setAspect(a) },
                            shape = SegmentedButtonDefaults.itemShape(i, AspectMode.entries.size)
                        ) { Text(a.label) }
                    }
                }
                Label("Buffering")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BufferMode.entries.forEach { b ->
                        FilterChip(selected = settings.buffer == b, onClick = { vm.setBuffer(b) }, label = { Text(b.label) }, shape = CircleShape)
                    }
                }
                Text(settings.buffer.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SwitchRow("Auto-switch stream", "If a stream fails, try another source of the same channel", settings.autoFallback, vm::setAutoFallback)
            }
        }

        item {
            SettingsCard("TV links (playlists)") {
                Text(
                    "Channels come from online M3U links. Add your own link to get more channels.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (playlists.isEmpty()) {
                    Text("No extra playlists added.", style = MaterialTheme.typography.bodyMedium)
                }
                playlists.forEach { p -> PlaylistRow(p, vm) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showAddPlaylist = true }) { Icon(Icons.Filled.Add, null); Text("  Add playlist") }
                    OutlinedButton(onClick = { showAddChannel = true }) { Icon(Icons.Filled.Add, null); Text("  Add channel") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { vm.refresh() }, enabled = !syncing) { Icon(Icons.Filled.Refresh, null); Text("  Update list") }
                    OutlinedButton(onClick = { vm.loadAllLanguages() }, enabled = !syncing) { Icon(Icons.Filled.Language, null); Text("  All languages") }
                    if (syncing) CircularProgressIndicator(Modifier.padding(start = 4.dp), strokeWidth = 3.dp)
                }
            }
        }

        item {
            SettingsCard("Channel check") {
                Text(
                    "Tests every channel of the selected language and hides the ones that do not answer.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val p = progress
                if (p != null) {
                    LinearProgressIndicator(progress = { p.first / p.second.toFloat().coerceAtLeast(1f) }, modifier = Modifier.fillMaxWidth())
                    Text("Checking ${p.first} / ${p.second}", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.checkLinks() }) {
                        if (p != null) { Icon(Icons.Filled.Stop, null); Text("  Stop") } else Text("🔍 Check links now")
                    }
                    OutlinedButton(onClick = { vm.showHidden() }, enabled = deadCount > 0) { Text("Show hidden ($deadCount)") }
                }
                OutlinedButton(onClick = { vm.restoreDeleted() }, enabled = deletedCount > 0) { Text("Restore deleted ($deletedCount)") }
            }
        }

        item {
            SettingsCard("Data") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DangerButton("Clear favorites") { vm.clearFavorites() }
                    DangerButton("Clear history") { vm.clearHistory() }
                    DangerButton("Clear cache") { vm.clearCache() }
                }
            }
        }

        item {
            SettingsCard("About") {
                OutlinedButton(onClick = { showAbout = true }) { Icon(Icons.Filled.Info, null); Text("  About Us") }
                Text("Tamil Live TV · Version 2.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showAbout) AboutDialog { showAbout = false }
    if (showAddPlaylist) AddPlaylistDialog(onDismiss = { showAddPlaylist = false }, onAdd = { n, u -> vm.addPlaylist(n, u) })
    if (showAddChannel) AddChannelDialog(languages.map { it.language }, onDismiss = { showAddChannel = false }, onAdd = vm::addCustomChannel)
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun DangerButton(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) { Text(text, color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun LanguageDropdown(selected: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = if (selected == "Undefined") "Other" else selected,
            onValueChange = {}, readOnly = true,
            label = { Text("Default language") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (options.ifEmpty { listOf("Tamil") }).forEach { l ->
                DropdownMenuItem(text = { Text(if (l == "Undefined") "Other" else l) }, onClick = { onSelect(l); expanded = false })
            }
        }
    }
}

@Composable
private fun PlaylistRow(p: PlaylistEntity, vm: MainViewModel) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(p.name, style = MaterialTheme.typography.titleSmall)
            Text("${p.channelCount} channels", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = p.enabled, onCheckedChange = { vm.setPlaylistEnabled(p, it) })
        IconButton(onClick = { vm.removePlaylist(p) }) { Icon(Icons.Filled.DeleteOutline, "Remove", tint = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun AddPlaylistDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add playlist link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(
                    url, { url = it }, label = { Text("M3U link (https://…/list.m3u)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
            }
        },
        confirmButton = {
            TextButton(enabled = url.startsWith("http"), onClick = { onAdd(name, url); onDismiss() }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddChannelDialog(languages: List<String>, onDismiss: () -> Unit, onAdd: (String, String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var logo by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("Tamil") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Channel name") }, singleLine = true)
                OutlinedTextField(url, { url = it }, label = { Text("Stream link (.m3u8)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                OutlinedTextField(logo, { logo = it }, label = { Text("Logo link (optional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                OutlinedTextField(category, { category = it }, label = { Text("Category (News, Movies…)") }, singleLine = true)
                OutlinedTextField(language, { language = it }, label = { Text("Language") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && url.startsWith("http"), onClick = { onAdd(name, url, logo, category, language); onDismiss() }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
