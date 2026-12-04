package com.djbrowser.app

import android.app.Application
import android.graphics.Bitmap
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.djbrowser.app.data.Bookmark
import com.djbrowser.app.data.HistoryEntry
import com.djbrowser.app.model.BrowserSettings
import com.djbrowser.app.model.Suggestion
import com.djbrowser.app.model.SuggestionType
import com.djbrowser.app.model.TabItem
import com.djbrowser.app.model.isLikelyUrl
import com.djbrowser.app.model.toBrowsableUrl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class BrowserUiState(
    val tabs: List<TabItem> = emptyList(),
    val activeTabId: String? = null,
    val settings: BrowserSettings = BrowserSettings(),
    val history: List<HistoryEntry> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val isPrivateMode: Boolean = false,
    val showTabOverview: Boolean = false,
    val showMenu: Boolean = false,
    val showAddressBar: Boolean = false,
    val addressText: String = "",
    val suggestions: List<Suggestion> = emptyList(),
    val blockedCount: Int = 0,
    val snackbar: String? = null
)

class BrowserViewModel(app: Application) : AndroidViewModel(app) {

    private val appRef = app as BrowserApp
    private val webViews = mutableMapOf<String, WebView>()

    private val _tabs = MutableStateFlow<List<TabItem>>(emptyList())
    private val _activeTabId = MutableStateFlow<String?>(null)
    private val _isPrivate = MutableStateFlow(false)
    private val _showTabs = MutableStateFlow(false)
    private val _showMenu = MutableStateFlow(false)
    private val _showAddress = MutableStateFlow(false)
    private val _addressText = MutableStateFlow("")
    private val _suggestions = MutableStateFlow<List<Suggestion>>(emptyList())
    private val _blocked = MutableStateFlow(0)
    private val _snackbar = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BrowserUiState> = combine(
        combine(_tabs, _activeTabId) { t, a -> t to a },
        combine(
            combine(_isPrivate, _showTabs) { p, s -> p to s },
            combine(
                combine(_showMenu, _showAddress) { m, a -> m to a },
                combine(
                    combine(_addressText, _suggestions) { t, s -> t to s },
                    combine(_blocked, _snackbar) { b, s -> b to s }
                )
            )
        )
    ) { (tabs, active), (((priv, showTabs), (menu, addr)), ((addrText, sugg), (blocked, snack))) ->
        BrowserUiState(tabs, active, settings.value, history.value, bookmarks.value,
            priv, showTabs, menu, addr, addrText, sugg, blocked, snack)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserUiState())

    val settings: StateFlow<BrowserSettings> =
        appRef.settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserSettings())

    val history: StateFlow<List<HistoryEntry>> =
        appRef.db.historyDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<Bookmark>> =
        appRef.db.bookmarkDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            settings.collect { s ->
                if (s.privateByDefault) _isPrivate.value = true
            }
        }
        newTab(settings.value.privateByDefault)
    }

    // ---------- Tabs ----------
    fun newTab(private: Boolean = _isPrivate.value, url: String? = null) {
        val id = UUID.randomUUID().toString()
        val tab = TabItem(id = id, url = url ?: "https://www.google.com", isPrivate = private)
        _tabs.value = _tabs.value + tab
        _activeTabId.value = id
        _showTabs.value = false
        _showAddress.value = false
    }

    fun switchTab(id: String) {
        _activeTabId.value = id
        _showTabs.value = false
        _showAddress.value = false
        _isPrivate.value = _tabs.value.firstOrNull { it.id == id }?.isPrivate ?: false
    }

    fun closeTab(id: String) {
        webViews.remove(id)?.destroy()
        val remaining = _tabs.value.filter { it.id != id }
        if (remaining.isEmpty()) {
            newTab(_isPrivate.value)
            return
        }
        _tabs.value = remaining
        if (_activeTabId.value == id) _activeTabId.value = remaining.last().id
    }

    fun closeAllTabs() {
        webViews.values.forEach { it.destroy() }
        webViews.clear()
        _tabs.value = emptyList()
        newTab(_isPrivate.value)
    }

    fun activeTab(): TabItem? = _tabs.value.firstOrNull { it.id == _activeTabId.value }
    fun webViewFor(id: String): WebView? = webViews[id]
    fun registerWebView(id: String, wv: WebView) { webViews[id] = wv }
    fun allWebViews(): Collection<WebView> = webViews.values

    fun updateTab(id: String, transform: (TabItem) -> TabItem) {
        _tabs.value = _tabs.value.map { if (it.id == id) transform(it) else it }
    }

    // ---------- Navigation ----------
    fun navigate(url: String) {
        val tab = activeTab() ?: return
        val target = url.toBrowsableUrl(settings.value.searchEngine)
        updateTab(tab.id) { it.copy(url = target, isLoading = true) }
        webViews[tab.id]?.loadUrl(target)
        _showAddress.value = false
        _suggestions.value = emptyList()
    }

    fun goBack() { webViews[_activeTabId.value]?.goBack() }
    fun goForward() { webViews[_activeTabId.value]?.goForward() }
    fun reload() { webViews[_activeTabId.value]?.reload() }
    fun stopLoading() { webViews[_activeTabId.value]?.stopLoading() }

    fun onPageFinished(tabId: String, url: String, title: String, favicon: Bitmap?) {
        updateTab(tabId) {
            it.copy(url = url, title = title.ifBlank { it.title }, favicon = favicon, isLoading = false, progress = 100)
        }
        val tab = _tabs.value.firstOrNull { t -> t.id == tabId } ?: return
        if (!tab.isPrivate && settings.value.saveHistory && url.startsWith("http")) {
            viewModelScope.launch {
                appRef.db.historyDao().insert(HistoryEntry(url = url, title = title))
            }
        }
        viewModelScope.launch {
            val bm = appRef.db.bookmarkDao().findByUrl(url)
            updateTab(tabId) { it.copy(isBookmarked = bm != null) }
        }
    }

    fun onProgress(tabId: String, progress: Int) {
        updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
    }

    fun onNavState(tabId: String, back: Boolean, fwd: Boolean) {
        updateTab(tabId) { it.copy(canGoBack = back, canGoForward = fwd) }
    }

    // ---------- Address / suggestions ----------
    fun setAddressText(text: String) {
        _addressText.value = text
        if (text.isBlank()) { _suggestions.value = emptyList(); return }
        viewModelScope.launch {
            val q = text.trim()
            val list = mutableListOf<Suggestion>()
            if (q.isNotBlank()) {
                appRef.db.historyDao().search(q).take(5).forEach {
                    list += Suggestion(it.title.ifBlank { it.url }, it.url, SuggestionType.HISTORY)
                }
                appRef.db.bookmarkDao().observeAll().let { /* bookmarks filtered in memory below */ }
                bookmarks.value.filter { it.title.contains(q, true) || it.url.contains(q, true) }
                    .take(3).forEach { list += Suggestion(it.title, it.url, SuggestionType.BOOKMARK) }
                if (q.isLikelyUrl()) list += Suggestion(q, q.toBrowsableUrl(settings.value.searchEngine), SuggestionType.URL)
                else list += Suggestion("Search: $q", settings.value.searchEngine.searchUrl(q), SuggestionType.SEARCH)
            }
            _suggestions.value = list.distinctBy { it.url }.take(8)
        }
    }

    fun openAddressBar() { _showAddress.value = true; _addressText.value = activeTab()?.url ?: "" }
    fun closeAddressBar() { _showAddress.value = false; _suggestions.value = emptyList() }

    // ---------- Bookmarks / History ----------
    fun toggleBookmark() {
        val tab = activeTab() ?: return
        viewModelScope.launch {
            val existing = appRef.db.bookmarkDao().findByUrl(tab.url)
            if (existing != null) {
                appRef.db.bookmarkDao().deleteByUrl(tab.url)
                updateTab(tab.id) { it.copy(isBookmarked = false) }
                _snackbar.value = "Bookmark removed"
            } else {
                appRef.db.bookmarkDao().insert(Bookmark(url = tab.url, title = tab.title))
                updateTab(tab.id) { it.copy(isBookmarked = true) }
                _snackbar.value = "Bookmarked ✓"
            }
        }
    }

    fun deleteHistory(id: Long) = viewModelScope.launch { appRef.db.historyDao().deleteById(id) }
    fun clearHistory() = viewModelScope.launch { appRef.db.historyDao().clearAll(); _snackbar.value = "History cleared" }
    fun deleteBookmark(id: Long) = viewModelScope.launch { appRef.db.bookmarkDao().deleteById(id) }
    fun clearBookmarks() = viewModelScope.launch { appRef.db.bookmarkDao().clearAll() }

    // ---------- UI state ----------
    fun setShowTabs(v: Boolean) { _showTabs.value = v }
    fun setShowMenu(v: Boolean) { _showMenu.value = v }
    fun togglePrivate() {
        _isPrivate.value = !_isPrivate.value
        _snackbar.value = if (_isPrivate.value) "🕶 Private mode ON — nothing will be saved" else "Private mode OFF"
        _showMenu.value = false
    }
    fun incrementBlocked() { _blocked.value += 1 }
    fun consumeSnackbar() { _snackbar.value = null }

    // ---------- Settings passthrough ----------
    fun setSearchEngine(e: com.djbrowser.app.model.SearchEngine) = viewModelScope.launch { appRef.settingsRepo.setSearchEngine(e) }
    fun setThemeMode(m: com.djbrowser.app.model.ThemeMode) = viewModelScope.launch { appRef.settingsRepo.setThemeMode(m) }
    fun setAdBlock(v: Boolean) = viewModelScope.launch { appRef.settingsRepo.setAdBlock(v) }
    fun setPrivateDefault(v: Boolean) = viewModelScope.launch { appRef.settingsRepo.setPrivateDefault(v) }
    fun setDesktopMode(v: Boolean) = viewModelScope.launch { appRef.settingsRepo.setDesktopMode(v) }
    fun setJavascript(v: Boolean) = viewModelScope.launch { appRef.settingsRepo.setJavascript(v) }
    fun setSaveHistory(v: Boolean) = viewModelScope.launch { appRef.settingsRepo.setSaveHistory(v) }
    fun setAutoClear(v: Boolean) = viewModelScope.launch { appRef.settingsRepo.setAutoClear(v) }
    fun setFontScale(v: Float) = viewModelScope.launch { appRef.settingsRepo.setFontScale(v) }
    fun setShowShortcuts(v: Boolean) = viewModelScope.launch { appRef.settingsRepo.setShowShortcuts(v) }
}
