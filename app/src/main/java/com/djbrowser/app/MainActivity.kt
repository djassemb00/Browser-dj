package com.djbrowser.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import com.djbrowser.app.ui.BrowserRoot
import com.djbrowser.app.ui.theme.BrowserDJTheme
import com.djbrowser.app.model.ThemeMode

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: BrowserViewModel
    private var fileChooserCallback: ((Array<Uri>?) -> Unit)? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = when {
            result.resultCode != Activity.RESULT_OK -> null
            result.data?.data != null -> arrayOf(result.data!!.data!!)
            result.data?.clipData != null -> {
                val clip = result.data!!.clipData!!
                Array(clip.itemCount) { clip.getItemAt(it).uri }
            }
            else -> null
        }
        fileChooserCallback?.invoke(uris)
        fileChooserCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[BrowserViewModel::class.java]

        // Handle shared text / opened links
        handleIntent(intent)

        setContent {
            val settings = androidx.compose.runtime.collectAsState(viewModel.settings)
            BrowserDJTheme(mode = settings.value.themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    BrowserRoot(
                        viewModel = viewModel,
                        onShowFileChooser = { callback, params ->
                            fileChooserCallback = callback
                            val intent = params.createIntent().apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                            }
                            runCatching { fileChooserLauncher.launch(intent) }
                                .onFailure { fileChooserCallback?.invoke(null); fileChooserCallback = null }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!text.isNullOrBlank()) viewModel.navigate(text)
            }
            Intent.ACTION_VIEW -> {
                intent.dataString?.let { viewModel.navigate(it) }
            }
        }
    }

    override fun onBackPressed() {
        val state = viewModel.uiState.value
        when {
            state.showTabOverview -> viewModel.setShowTabs(false)
            state.showMenu -> viewModel.setShowMenu(false)
            state.showAddressBar -> viewModel.closeAddressBar()
            else -> {
                val tab = state.tabs.firstOrNull { it.id == state.activeTabId }
                val wv: WebView? = tab?.let { viewModel.webViewFor(it.id) }
                if (wv?.canGoBack() == true) wv.goBack()
                else if (state.tabs.size > 1) tab?.let { viewModel.closeTab(it.id) }
                else super.onBackPressed()
            }
        }
    }

    override fun onDestroy() {
        if (viewModel.settings.value.autoClearOnExit) {
            com.djbrowser.app.util.BrowserUtil.clearAllData(this, viewModel.allWebViews())
        }
        super.onDestroy()
    }
}
