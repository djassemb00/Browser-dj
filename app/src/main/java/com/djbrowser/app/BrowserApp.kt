package com.djbrowser.app

import android.app.Application
import android.webkit.WebView
import com.djbrowser.app.data.AppDatabase
import com.djbrowser.app.data.SettingsRepository

class BrowserApp : Application() {
    lateinit var db: AppDatabase
        private set
    lateinit var settingsRepo: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        db = AppDatabase.getInstance(this)
        settingsRepo = SettingsRepository(this)
        // Warm up WebView so first tab opens fast
        runCatching { WebView(this).destroy() }
    }
}
