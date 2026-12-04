package com.djbrowser.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.djbrowser.app.model.BrowserSettings
import com.djbrowser.app.model.SearchEngine
import com.djbrowser.app.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "browser_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val ENGINE = stringPreferencesKey("search_engine")
        val THEME = stringPreferencesKey("theme_mode")
        val AD_BLOCK = booleanPreferencesKey("ad_block")
        val PRIVATE_DEFAULT = booleanPreferencesKey("private_default")
        val DESKTOP = booleanPreferencesKey("desktop_mode")
        val JS = booleanPreferencesKey("javascript")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val AUTO_CLEAR = booleanPreferencesKey("auto_clear")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val SHOW_SHORTCUTS = booleanPreferencesKey("show_shortcuts")
    }

    val settings: Flow<BrowserSettings> = context.dataStore.data.map { prefs ->
        BrowserSettings(
            searchEngine = runCatching { SearchEngine.valueOf(prefs[Keys.ENGINE] ?: "GOOGLE") }.getOrDefault(SearchEngine.GOOGLE),
            themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            adBlockEnabled = prefs[Keys.AD_BLOCK] ?: true,
            privateByDefault = prefs[Keys.PRIVATE_DEFAULT] ?: false,
            desktopMode = prefs[Keys.DESKTOP] ?: false,
            javascriptEnabled = prefs[Keys.JS] ?: true,
            saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            autoClearOnExit = prefs[Keys.AUTO_CLEAR] ?: false,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            showHomeShortcuts = prefs[Keys.SHOW_SHORTCUTS] ?: true
        )
    }

    suspend fun update(transform: (BrowserSettings) -> BrowserSettings) {
        // Read current via first() is avoided; we apply partial edits in callers instead.
        // This helper is kept for completeness — callers use specific setters below.
    }

    suspend fun setSearchEngine(e: SearchEngine) = context.dataStore.edit { it[Keys.ENGINE] = e.name }
    suspend fun setThemeMode(m: ThemeMode) = context.dataStore.edit { it[Keys.THEME] = m.name }
    suspend fun setAdBlock(v: Boolean) = context.dataStore.edit { it[Keys.AD_BLOCK] = v }
    suspend fun setPrivateDefault(v: Boolean) = context.dataStore.edit { it[Keys.PRIVATE_DEFAULT] = v }
    suspend fun setDesktopMode(v: Boolean) = context.dataStore.edit { it[Keys.DESKTOP] = v }
    suspend fun setJavascript(v: Boolean) = context.dataStore.edit { it[Keys.JS] = v }
    suspend fun setSaveHistory(v: Boolean) = context.dataStore.edit { it[Keys.SAVE_HISTORY] = v }
    suspend fun setAutoClear(v: Boolean) = context.dataStore.edit { it[Keys.AUTO_CLEAR] = v }
    suspend fun setFontScale(v: Float) = context.dataStore.edit { it[Keys.FONT_SCALE] = v }
    suspend fun setShowShortcuts(v: Boolean) = context.dataStore.edit { it[Keys.SHOW_SHORTCUTS] = v }
}
