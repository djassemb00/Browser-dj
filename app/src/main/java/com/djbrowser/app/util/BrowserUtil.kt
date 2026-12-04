package com.djbrowser.app.util

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebView
import java.io.File

object BrowserUtil {

    fun clearAllData(context: Context, webViews: Collection<WebView>) {
        webViews.forEach { runCatching { it.clearCache(true); it.clearHistory(); it.clearFormData() } }
        CookieManager.getInstance().apply { removeAllCookies(null); flush() }
        WebView(context).apply { clearCache(true); clearHistory(); destroy() }
        context.deleteDatabase("webview.db")
        context.deleteDatabase("webviewCache.db")
    }

    fun downloadFile(context: Context, url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setTitle(fileName)
            setDescription("Downloading via Browser DJ")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir("Download", fileName)
            if (userAgent != null) addRequestHeader("User-Agent", userAgent)
            if (mimeType != null) setMimeType(mimeType)
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        runCatching { dm?.enqueue(request) }
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share via"))
    }

    fun openExternal(context: Context, url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            })
        }
    }

    fun hostOf(url: String): String = runCatching { Uri.parse(url).host ?: url }.getOrDefault(url)

    fun faviconUrl(url: String): String {
        val host = hostOf(url)
        return "https://www.google.com/s2/favicons?domain=$host&sz=64"
    }

    fun applyPrivateMode(webView: WebView) {
        webView.settings.apply {
            cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
            domStorageEnabled = false
            databaseEnabled = false
            javaScriptEnabled = true
            mediaPlaybackRequiresUserGesture = true
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, false)
        }
    }

    fun applyNormalMode(webView: WebView, desktop: Boolean, js: Boolean, fontScale: Float) {
        webView.settings.apply {
            cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
            domStorageEnabled = true
            databaseEnabled = true
            javaScriptEnabled = js
            textZoom = (fontScale * 100).toInt()
            userAgentString = if (desktop) {
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            } else null
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }
    }

    fun downloadsDir(context: Context): File =
        File(context.getExternalFilesDir(null), "downloads").apply { mkdirs() }
}
