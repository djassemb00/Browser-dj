package com.djbrowser.app.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.djbrowser.app.BrowserViewModel
import com.djbrowser.app.data.AdBlocker
import com.djbrowser.app.model.SuggestionType
import com.djbrowser.app.model.TabItem
import com.djbrowser.app.ui.screens.BookmarksScreen
import com.djbrowser.app.ui.screens.HistoryScreen
import com.djbrowser.app.ui.screens.HomeScreen
import com.djbrowser.app.ui.screens.SettingsScreen
import com.djbrowser.app.util.BrowserUtil
import kotlinx.coroutines.launch

private enum class Screen { BROWSER, HISTORY, BOOKMARKS, SETTINGS }

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserRoot(
    viewModel: BrowserViewModel,
    onShowFileChooser: (callback: (Array<Uri>?) -> Unit, params: android.webkit.WebChromeClient.FileChooserParams) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var screen by remember { mutableStateOf(Screen.BROWSER) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbar) {
        state.snackbar?.let {
            snackbarHost.showSnackbar(it)
            viewModel.consumeSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (screen == Screen.BROWSER) {
                BrowserTopBar(
                    tab = state.tabs.firstOrNull { it.id == state.activeTabId },
                    isPrivate = state.isPrivateMode,
                    tabCount = state.tabs.size,
                    onAddressClick = { viewModel.openAddressBar() },
                    onTabClick = { viewModel.setShowTabs(true) },
                    onMenuClick = { viewModel.setShowMenu(true) }
                )
            } else {
                TopAppBar(
                    title = { Text(when (screen) {
                        Screen.HISTORY -> "History"
                        Screen.BOOKMARKS -> "Bookmarks"
                        Screen.SETTINGS -> "Settings"
                        else -> "Browser DJ"
                    }) },
                    navigationIcon = {
                        IconButton(onClick = { screen = Screen.BROWSER }) {
                            Icon(Icons.Filled.ArrowBack, "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            }
        },
        bottomBar = {
            if (screen == Screen.BROWSER) {
                BrowserBottomBar(
                    tab = state.tabs.firstOrNull { it.id == state.activeTabId },
                    onBack = { viewModel.goBack() },
                    onForward = { viewModel.goForward() },
                    onReload = {
                        val t = state.tabs.firstOrNull { it.id == state.activeTabId }
                        if (t?.isLoading == true) viewModel.stopLoading() else viewModel.reload()
                    },
                    onHome = { viewModel.navigate("https://www.google.com") },
                    onBookmark = { viewModel.toggleBookmark() },
                    onNewTab = { viewModel.newTab() }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (screen) {
                Screen.BROWSER -> {
                    val activeTab = state.tabs.firstOrNull { it.id == state.activeTabId }
                    if (activeTab == null) {
                        HomeScreen(
                            onNavigate = { viewModel.navigate(it) },
                            onOpenHistory = { screen = Screen.HISTORY },
                            onOpenBookmarks = { screen = Screen.BOOKMARKS },
                            showShortcuts = settings.showHomeShortcuts
                        )
                    } else {
                        // Keep every tab's WebView composed (hidden when inactive)
                        // so back/forward history survives tab switches.
                        state.tabs.forEach { tab ->
                            val isActive = tab.id == activeTab.id
                            TabWebView(
                                tab = tab,
                                viewModel = viewModel,
                                onShowFileChooser = onShowFileChooser,
                                modifier = if (isActive) Modifier.fillMaxSize() else Modifier.size(0.dp)
                            )
                        }
                    }
                }
                Screen.HISTORY -> HistoryScreen(
                    history = state.history,
                    onOpen = { viewModel.navigate(it); screen = Screen.BROWSER },
                    onDelete = { viewModel.deleteHistory(it) },
                    onClearAll = { viewModel.clearHistory() }
                )
                Screen.BOOKMARKS -> BookmarksScreen(
                    bookmarks = state.bookmarks,
                    onOpen = { viewModel.navigate(it); screen = Screen.BROWSER },
                    onDelete = { viewModel.deleteBookmark(it) }
                )
                Screen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onSearchEngine = { viewModel.setSearchEngine(it) },
                    onTheme = { viewModel.setThemeMode(it) },
                    onAdBlock = { viewModel.setAdBlock(it) },
                    onPrivateDefault = { viewModel.setPrivateDefault(it) },
                    onDesktop = { viewModel.setDesktopMode(it) },
                    onJavascript = { viewModel.setJavascript(it) },
                    onSaveHistory = { viewModel.setSaveHistory(it) },
                    onAutoClear = { viewModel.setAutoClear(it) },
                    onFontScale = { viewModel.setFontScale(it) },
                    onShowShortcuts = { viewModel.setShowShortcuts(it) },
                    onClearData = {
                        BrowserUtil.clearAllData(context, viewModel.allWebViews())
                        scope.launch { snackbarHost.showSnackbar("All browsing data cleared ✓") }
                    }
                )
            }

            // Progress bar
            val progress = activeTabProgress(state.tabs, state.activeTabId)
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }

            // Address bar overlay
            if (state.showAddressBar) {
                AddressBarOverlay(
                    text = state.addressText,
                    suggestions = state.suggestions,
                    onTextChange = { viewModel.setAddressText(it) },
                    onSubmit = { viewModel.navigate(it) },
                    onClose = { viewModel.closeAddressBar() },
                    onSuggestionClick = { viewModel.navigate(it) }
                )
            }

            // Tab overview
            if (state.showTabOverview) {
                TabOverview(
                    tabs = state.tabs,
                    activeId = state.activeTabId,
                    onSelect = { viewModel.switchTab(it) },
                    onClose = { viewModel.closeTab(it) },
                    onNewTab = { viewModel.newTab() },
                    onCloseAll = { viewModel.closeAllTabs() },
                    onDismiss = { viewModel.setShowTabs(false) }
                )
            }

            // Menu sheet
            if (state.showMenu) {
                MenuSheet(
                    tab = state.tabs.firstOrNull { it.id == state.activeTabId },
                    isPrivate = state.isPrivateMode,
                    blockedCount = state.blockedCount,
                    onDismiss = { viewModel.setShowMenu(false) },
                    onNewTab = { viewModel.newTab(); viewModel.setShowMenu(false) },
                    onNewPrivateTab = { viewModel.newTab(private = true); viewModel.setShowMenu(false) },
                    onTogglePrivate = { viewModel.togglePrivate() },
                    onShare = {
                        state.tabs.firstOrNull { it.id == state.activeTabId }?.let {
                            BrowserUtil.shareText(context, "${it.title}\n${it.url}")
                        }
                        viewModel.setShowMenu(false)
                    },
                    onOpenHistory = { screen = Screen.HISTORY; viewModel.setShowMenu(false) },
                    onOpenBookmarks = { screen = Screen.BOOKMARKS; viewModel.setShowMenu(false) },
                    onOpenSettings = { screen = Screen.SETTINGS; viewModel.setShowMenu(false) },
                    onDesktopToggle = { viewModel.setDesktopMode(!settings.desktopMode); viewModel.setShowMenu(false) },
                    desktopMode = settings.desktopMode
                )
            }
        }
    }
}

private fun activeTabProgress(tabs: List<TabItem>, activeId: String?): Int =
    tabs.firstOrNull { it.id == activeId }?.progress ?: 0

// ---------------- Top / Bottom bars ----------------
@Composable
private fun BrowserTopBar(
    tab: TabItem?,
    isPrivate: Boolean,
    tabCount: Int,
    onAddressClick: () -> Unit,
    onTabClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPrivate) {
                Box(
                    modifier = Modifier.padding(end = 6.dp).clip(CircleShape).background(Color(0xFF222222)).padding(6.dp)
                ) { Icon(Icons.Filled.VisibilityOff, "Private", tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
            Box(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onAddressClick() }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tab?.url?.take(42) ?: "Search or enter address",
                        maxLines = 1,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (tab == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onTabClick) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Tab, "Tabs")
                    if (tabCount > 1) Text("$tabCount", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.Center))
                }
            }
            IconButton(onClick = onMenuClick) { Icon(Icons.Filled.MoreVert, "Menu") }
        }
    }
}

@Composable
private fun BrowserBottomBar(
    tab: TabItem?,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onBookmark: () -> Unit,
    onNewTab: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = tab?.canGoBack == true) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = if (tab?.canGoBack == true) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
            }
            IconButton(onClick = onForward, enabled = tab?.canGoForward == true) {
                Icon(Icons.Filled.ArrowForward, "Forward", tint = if (tab?.canGoForward == true) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
            }
            IconButton(onClick = onReload) {
                Icon(if (tab?.isLoading == true) Icons.Filled.Close else Icons.Filled.Refresh, "Reload")
            }
            IconButton(onClick = onHome) { Icon(Icons.Filled.Home, "Home") }
            IconButton(onClick = onBookmark) {
                Icon(if (tab?.isBookmarked == true) Icons.Filled.Star else Icons.Outlined.Star, "Bookmark",
                    tint = if (tab?.isBookmarked == true) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onNewTab) { Icon(Icons.Filled.Add, "New tab") }
        }
    }
}

// ---------------- WebView ----------------
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TabWebView(
    tab: TabItem,
    viewModel: BrowserViewModel,
    onShowFileChooser: (callback: (Array<Uri>?) -> Unit, params: WebChromeClient.FileChooserParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                viewModel.registerWebView(tab.id, this)
                settings.apply {
                    javaScriptEnabled = javascriptEnabled
                    domStorageEnabled = true
                    databaseEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = true
                    allowContentAccess = true
                }
                if (tab.isPrivate) BrowserUtil.applyPrivateMode(this)
                else BrowserUtil.applyNormalMode(this, settings.desktopMode, settings.javascriptEnabled, settings.fontScale)

                webChromeClient = object : WebChromeClient() {
                    override fun onShowFileChooser(
                        view: WebView, filePathCallback: android.webkit.ValueCallback<Array<Uri>>,
                        fileChooserParams: FileChooserParams
                    ): Boolean {
                        onShowFileChooser({ filePathCallback.onReceiveValue(it) }, fileChooserParams)
                        return true
                    }
                    override fun onProgressChanged(view: WebView, newProgress: Int) {
                        viewModel.onProgress(tab.id, newProgress)
                    }
                    override fun onReceivedTitle(view: WebView, title: String) {
                        viewModel.updateTab(tab.id) { it.copy(title = title) }
                    }
                    override fun onReceivedIcon(view: WebView, icon: Bitmap?) {
                        if (icon != null) viewModel.updateTab(tab.id) { it.copy(favicon = icon) }
                    }
                }
                webViewClient = AdBlocker.webViewClient(object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url.toString()
                        return when {
                            url.startsWith("intent://") -> {
                                runCatching {
                                    context.startActivity(Intent.parseUri(url, Intent.URI_INTENT_SCHEME))
                                }
                                true
                            }
                            url.startsWith("mailto:") || url.startsWith("tel:") || url.startsWith("sms:") -> {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                true
                            }
                            else -> false
                        }
                    }
                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                        viewModel.updateTab(tab.id) { it.copy(isLoading = true, progress = 0) }
                    }
                    override fun onPageFinished(view: WebView, url: String) {
                        viewModel.onPageFinished(tab.id, url, view.title ?: "", null)
                    }
                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                        if (request.isForMainFrame) {
                            viewModel.updateTab(tab.id) { it.copy(isLoading = false) }
                        }
                    }
                    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        viewModel.onNavState(tab.id, view.canGoBack(), view.canGoForward())
                    }
                }, settings.adBlockEnabled)

                setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                    BrowserUtil.downloadFile(context, url, userAgent, contentDisposition, mimeType)
                }
                setOnLongClickListener {
                    val result = hitTestResult
                    if (result.type != WebView.HitTestResult.UNKNOWN_TYPE) {
                        val data = result.extra ?: return@setOnLongClickListener false
                        when (result.type) {
                            WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE,
                            WebView.HitTestResult.IMAGE_TYPE -> {
                                BrowserUtil.shareText(context, data)
                            }
                            WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                                BrowserUtil.shareText(context, data)
                            }
                        }
                        true
                    } else false
                }
                loadUrl(tab.url)
            }
        },
        update = { wv ->
            // Re-apply settings when they change
            if (tab.isPrivate) BrowserUtil.applyPrivateMode(wv)
            else BrowserUtil.applyNormalMode(wv, settings.desktopMode, settings.javascriptEnabled, settings.fontScale)
        }
    )
}

// ---------------- Address bar overlay ----------------
@Composable
private fun AddressBarOverlay(
    text: String,
    suggestions: List<com.djbrowser.app.model.Suggestion>,
    onTextChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onClose: () -> Unit,
    onSuggestionClick: (String) -> Unit
) {
    var local by remember(text) { mutableStateOf(text) }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.98f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = local,
                    onValueChange = { local = it; onTextChange(it) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Search or enter address") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = {
                        if (local.isNotEmpty()) IconButton(onClick = { local = ""; onTextChange("") }) {
                            Icon(Icons.Filled.Clear, "Clear")
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onSubmit(local) }),
                    shape = RoundedCornerShape(28.dp)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
            }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(suggestions) { s ->
                    ListItem(
                        headlineContent = { Text(s.title, maxLines = 1) },
                        supportingContent = { Text(s.url, maxLines = 1) },
                        leadingContent = {
                            Icon(
                                when (s.type) {
                                    SuggestionType.HISTORY -> Icons.Filled.History
                                    SuggestionType.BOOKMARK -> Icons.Filled.Star
                                    SuggestionType.URL -> Icons.Filled.Link
                                    SuggestionType.SEARCH -> Icons.Filled.Search
                                }, null
                            )
                        },
                        modifier = Modifier.clickable { onSuggestionClick(s.url) }
                    )
                }
            }
        }
    }
}

// ---------------- Tab overview ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabOverview(
    tabs: List<TabItem>,
    activeId: String?,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onNewTab: () -> Unit,
    onCloseAll: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${tabs.size} tab${if (tabs.size != 1) "s" else ""}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = onNewTab) { Text("+ New") }
                TextButton(onClick = onCloseAll) { Text("Close all") }
            }
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(tabs) { tab ->
                Card(
                    modifier = Modifier.width(150.dp).height(190.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (tab.id == activeId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (tab.isPrivate) Icon(Icons.Filled.VisibilityOff, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tab.title, maxLines = 1, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onClose(tab.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Close, "Close", modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { onSelect(tab.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(BrowserUtil.hostOf(tab.url), style = MaterialTheme.typography.labelSmall, maxLines = 2)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ---------------- Menu sheet ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuSheet(
    tab: TabItem?,
    isPrivate: Boolean,
    blockedCount: Int,
    desktopMode: Boolean,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onTogglePrivate: () -> Unit,
    onShare: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSettings: () -> Unit,
    onDesktopToggle: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Menu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            MenuItem(Icons.Filled.Add, "New tab", onNewTab)
            MenuItem(Icons.Filled.VisibilityOff, "New private tab", onNewPrivateTab)
            MenuItem(if (isPrivate) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                if (isPrivate) "Private mode: ON" else "Private mode: OFF", onTogglePrivate)
            HorizontalDivider()
            MenuItem(Icons.Filled.Share, "Share page", onShare)
            MenuItem(Icons.Filled.History, "History", onOpenHistory)
            MenuItem(Icons.Filled.Star, "Bookmarks", onOpenBookmarks)
            MenuItem(Icons.Filled.DesktopWindows, if (desktopMode) "Desktop site: ON" else "Desktop site", onDesktopToggle)
            if (blockedCount > 0) MenuItem(Icons.Filled.Shield, "Ads blocked: $blockedCount", {})
            HorizontalDivider()
            MenuItem(Icons.Filled.Settings, "Settings", onOpenSettings)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MenuItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { Icon(icon, null) },
        modifier = Modifier.clickable { onClick() }
    )
}
