package com.djbrowser.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.djbrowser.app.data.Bookmark
import com.djbrowser.app.data.HistoryEntry
import com.djbrowser.app.model.BrowserSettings
import com.djbrowser.app.model.SearchEngine
import com.djbrowser.app.model.ThemeMode
import com.djbrowser.app.util.BrowserUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------- Home ----------------
@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit,
    showShortcuts: Boolean
) {
    val shortcuts = listOf(
        "YouTube" to "https://www.youtube.com",
        "Google" to "https://www.google.com",
        "Wikipedia" to "https://www.wikipedia.org",
        "GitHub" to "https://github.com",
        "X" to "https://x.com",
        "Instagram" to "https://www.instagram.com",
        "ChatGPT" to "https://chat.openai.com",
        "Reddit" to "https://www.reddit.com"
    )
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier.size(84.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text("DJ", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text("Browser DJ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Private • Fast • Yours alone", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        if (showShortcuts) {
            Text("Quick access", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(shortcuts) { (name, url) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onNavigate(url) }) {
                        Box(
                            modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) { Text(name.first().toString(), fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.height(4.dp))
                        Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onOpenHistory) { Icon(Icons.Filled.History, null); Spacer(Modifier.width(6.dp)); Text("History") }
            OutlinedButton(onClick = onOpenBookmarks) { Icon(Icons.Filled.Star, null); Spacer(Modifier.width(6.dp)); Text("Bookmarks") }
        }
        Spacer(Modifier.height(16.dp))
        Text("🕶 Private mode keeps nothing on this device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------- History ----------------
@Composable
fun HistoryScreen(
    history: List<HistoryEntry>,
    onOpen: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (history.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.History, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text("No history yet")
                    Text("Pages you visit will appear here", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClearAll) { Text("Clear all") }
            }
            LazyColumn {
                items(history) { entry ->
                    ListItem(
                        headlineContent = { Text(entry.title.ifBlank { entry.url }, maxLines = 1) },
                        supportingContent = { Text(entry.url, maxLines = 1) },
                        leadingContent = { Icon(Icons.Filled.Language, null) },
                        trailingContent = {
                            IconButton(onClick = { onDelete(entry.id) }) { Icon(Icons.Filled.Delete, "Delete") }
                        },
                        modifier = Modifier.clickable { onOpen(entry.url) }
                    )
                }
            }
        }
    }
}

// ---------------- Bookmarks ----------------
@Composable
fun BookmarksScreen(
    bookmarks: List<Bookmark>,
    onOpen: (String) -> Unit,
    onDelete: (Long) -> Unit
) {
    if (bookmarks.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Star, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text("No bookmarks yet")
                Text("Tap the star in the toolbar to save a page", style = MaterialTheme.typography.bodySmall)
            }
        }
    } else {
        LazyColumn {
            items(bookmarks) { bm ->
                ListItem(
                    headlineContent = { Text(bm.title, maxLines = 1) },
                    supportingContent = { Text(bm.url, maxLines = 1) },
                    leadingContent = { Icon(Icons.Filled.Star, null, tint = Color(0xFFFFC107)) },
                    trailingContent = { IconButton(onClick = { onDelete(bm.id) }) { Icon(Icons.Filled.Delete, "Delete") } },
                    modifier = Modifier.clickable { onOpen(bm.url) }
                )
            }
        }
    }
}

// ---------------- Settings ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    onSearchEngine: (SearchEngine) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onAdBlock: (Boolean) -> Unit,
    onPrivateDefault: (Boolean) -> Unit,
    onDesktop: (Boolean) -> Unit,
    onJavascript: (Boolean) -> Unit,
    onSaveHistory: (Boolean) -> Unit,
    onAutoClear: (Boolean) -> Unit,
    onFontScale: (Float) -> Unit,
    onShowShortcuts: (Boolean) -> Unit,
    onClearData: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Search engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SearchEngine.entries) { e ->
                FilterChip(
                    selected = settings.searchEngine == e,
                    onClick = { onSearchEngine(e) },
                    label = { Text(e.name) }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ThemeMode.entries) { m ->
                FilterChip(selected = settings.themeMode == m, onClick = { onTheme(m) }, label = { Text(m.name.lowercase().replaceFirstChar { it.uppercase() }) })
            }
        }
        Spacer(Modifier.height(8.dp))
        SettingSwitch("Ad & tracker blocker", "Block ads and trackers", settings.adBlockEnabled, onAdBlock)
        SettingSwitch("Private by default", "Always start in private mode", settings.privateByDefault, onPrivateDefault)
        SettingSwitch("Desktop site", "Request desktop version of sites", settings.desktopMode, onDesktop)
        SettingSwitch("JavaScript", "Allow JavaScript", settings.javascriptEnabled, onJavascript)
        SettingSwitch("Save history", "Remember visited pages", settings.saveHistory, onSaveHistory)
        SettingSwitch("Auto-clear on exit", "Wipe data when app closes", settings.autoClearOnExit, onAutoClear)
        SettingSwitch("Home shortcuts", "Show quick-access tiles", settings.showHomeShortcuts, onShowShortcuts)
        Spacer(Modifier.height(12.dp))
        Text("Text size: ${(settings.fontScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
        Slider(value = settings.fontScale, onValueChange = onFontScale, valueRange = 0.8f..1.5f, steps = 6)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClearData, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
            Text("Clear all browsing data")
        }
        Spacer(Modifier.height(8.dp))
        Text("Browser DJ v1.0.0 — made for one person: you. 🕶", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = value, onCheckedChange = onChange)
    }
}

fun formatDate(ts: Long): String =
    SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(ts))
