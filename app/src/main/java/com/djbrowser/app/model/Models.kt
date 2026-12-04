package com.djbrowser.app.model

import android.graphics.Bitmap

data class TabItem(
    val id: String,
    val url: String = "https://www.google.com",
    val title: String = "New Tab",
    val favicon: Bitmap? = null,
    val isPrivate: Boolean = false,
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isBookmarked: Boolean = false
)

enum class SearchEngine(val name: String, val queryUrl: String, val icon: String) {
    GOOGLE("Google", "https://www.google.com/search?q=", "G"),
    BING("Bing", "https://www.bing.com/search?q=", "B"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=", "🦆"),
    BRAVE("Brave", "https://search.brave.com/search?q=", "🦁"),
    YANDEX("Yandex", "https://yandex.com/search/?text=", "Y");

    fun searchUrl(query: String) = queryUrl + java.net.URLEncoder.encode(query, "UTF-8")
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val adBlockEnabled: Boolean = true,
    val privateByDefault: Boolean = false,
    val desktopMode: Boolean = false,
    val javascriptEnabled: Boolean = true,
    val saveHistory: Boolean = true,
    val autoClearOnExit: Boolean = false,
    val fontScale: Float = 1.0f,
    val showHomeShortcuts: Boolean = true
)

data class Suggestion(val title: String, val url: String, val type: SuggestionType)
enum class SuggestionType { HISTORY, BOOKMARK, SEARCH, URL }

fun String.toBrowsableUrl(engine: SearchEngine): String {
    val trimmed = trim()
    if (trimmed.isEmpty()) return "https://www.google.com"
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("file://")) return trimmed
    // Looks like a domain (no spaces, contains dot)
    if (!trimmed.contains(" ") && trimmed.contains(".")) return "https://$trimmed"
    return engine.searchUrl(trimmed)
}

fun String.isLikelyUrl(): Boolean {
    val t = trim()
    return (t.startsWith("http://") || t.startsWith("https://")) ||
        (!t.contains(" ") && t.contains(".") && !t.startsWith("."))
}
