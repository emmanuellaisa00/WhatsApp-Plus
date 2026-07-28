package com.arena.wacompanion.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode { LIGHT, DARK, SYSTEM }

private val LightColors = lightColorScheme(
    primary = Color(0xFF006D3B), secondary = Color(0xFF386A50), tertiary = Color(0xFF236B7B),
    surface = Color(0xFFFAFBF7), surfaceVariant = Color(0xFFDEE5DB)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF62DB9B), secondary = Color(0xFF9BD1AF), tertiary = Color(0xFF90CFDF),
    surface = Color(0xFF111411), surfaceVariant = Color(0xFF414942)
)

@Composable
fun CompanionTheme(themeMode: ThemeMode, dynamic: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val colorScheme = when {
        dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colorScheme, typography = CompanionTypography, content = content)
}
