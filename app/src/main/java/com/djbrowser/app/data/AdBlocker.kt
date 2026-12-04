package com.djbrowser.app.data

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

/**
 * Lightweight built-in ad / tracker blocker.
 * Intercepts requests to known ad & tracking hosts and returns an empty response.
 */
object AdBlocker {
    private val BLOCKED_HOSTS = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "googletagmanager.com", "google-analytics.com", "analytics.google.com",
        "facebook.net", "connect.facebook.net", "fbcdn.net",
        "amazon-adsystem.com", "adsrvr.org", "adnxs.com", "ads.yahoo.com",
        "criteo.com", "criteo.net", "hotjar.com", "mixpanel.com",
        "segment.io", "segment.com", "fullstory.com", "mouseflow.com",
        "taboola.com", "outbrain.com", "mgid.com", "revcontent.com",
        "popads.net", "popcash.net", "propellerads.com", "adsterra.com",
        "exoclick.com", "juicyads.com", "trafficjunky.net",
        "scorecardresearch.com", "quantserve.com", "matomo.cloud",
        "plausible.io", "posthog.com", "clarity.microsoft.com",
        "bing.com", // keep? no — remove generic; handled below via suffix list
        "adsrvr.org", "t.co", "bit.ly", "safebrowsing.googleapis.com"
    ) - setOf("bing.com") // bing is a search engine, never block it

    private val BLOCKED_SUFFIXES = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "googletagmanager.com", "google-analytics.com", "facebook.net",
        "amazon-adsystem.com", "adnxs.com", "criteo.com", "taboola.com",
        "outbrain.com", "mgid.com", "revcontent.com", "popads.net",
        "popcash.net", "propellerads.com", "adsterra.com", "exoclick.com",
        "hotjar.com", "mixpanel.com", "segment.io", "fullstory.com",
        "scorecardresearch.com", "quantserve.com", "clarity.microsoft.com"
    )

    fun shouldBlock(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val host = runCatching { java.net.URI(url).host ?: return false }.getOrNull() ?: return false
        val lower = host.lowercase()
        if (BLOCKED_HOSTS.contains(lower)) return true
        return BLOCKED_SUFFIXES.any { lower == it || lower.endsWith(".$it") }
    }

    fun webViewClient(delegate: WebViewClient, enabled: Boolean): WebViewClient =
        object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (enabled && shouldBlock(request.url.toString())) {
                    return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
                }
                return delegate.shouldInterceptRequest(view, request)
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                delegate.shouldOverrideUrlLoading(view, request)

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) =
                delegate.onPageStarted(view, url, favicon)

            override fun onPageFinished(view: WebView, url: String) = delegate.onPageFinished(view, url)

            override fun onProgressChanged(view: WebView, newProgress: Int) =
                delegate.onProgressChanged(view, newProgress)

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) =
                delegate.onReceivedError(view, request, error)

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: android.webkit.WebResourceResponse) =
                delegate.onReceivedHttpError(view, request, errorResponse)

            override fun onLoadResource(view: WebView, url: String) = delegate.onLoadResource(view, url)

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) =
                delegate.doUpdateVisitedHistory(view, url, isReload)

            override fun onFormResubmission(view: WebView, fromJs: Boolean, resend: Boolean) =
                delegate.onFormResubmission(view, fromJs, resend)

            override fun onReceivedSslError(view: WebView, handler: android.net.http.SslErrorHandler, error: android.net.http.SslError) =
                delegate.onReceivedSslError(view, handler, error)

            override fun onScaleChanged(view: WebView, oldScale: Float, newScale: Float) =
                delegate.onScaleChanged(view, oldScale, newScale)

            override fun onReceivedClientCertRequest(view: WebView, request: android.webkit.ClientCertRequest) =
                delegate.onReceivedClientCertRequest(view, request)

            override fun onSafeBrowsingHit(view: WebView, request: WebResourceRequest, threatType: Int, callback: android.webkit.SafeBrowsingResponse) =
                delegate.onSafeBrowsingHit(view, request, threatType, callback)

            override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean =
                delegate.onRenderProcessGone(view, detail)
        }
}
