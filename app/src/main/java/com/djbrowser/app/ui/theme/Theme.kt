package com.djbrowser.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.djbrowser.app.model.ThemeMode

val DjPrimary = Color(0xFF6C4CF1)
val DjPrimaryDark = Color(0xFF8B7CFF)
val DjSecondary = Color(0xFF00C2A8)
val DjBackgroundDark = Color(0xFF0F0F14)
val DjSurfaceDark = Color(0xFF1A1A22)
val DjBackgroundLight = Color(0xFFF7F7FB)
val DjSurfaceLight = Color(0xFFFFFFFF)

private val LightColors = lightColorScheme(
    primary = DjPrimary, secondary = DjSecondary,
    background = DjBackgroundLight, surface = DjSurfaceLight
)
private val DarkColors = darkColorScheme(
    primary = DjPrimaryDark, secondary = DjSecondary,
    background = DjBackgroundDark, surface = DjSurfaceDark
)

@Composable
fun BrowserDJTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content
    )
}
