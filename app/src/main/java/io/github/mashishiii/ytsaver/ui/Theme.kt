package io.github.mashishiii.ytsaver.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Red = Color(0xFFE53935)
private val RedDark = Color(0xFFFF6B5E)

private val Light = lightColorScheme(
    primary = Red, onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5), onPrimaryContainer = Color(0xFF410001),
    secondaryContainer = Color(0xFFF3E0DD),
)
private val Dark = darkColorScheme(
    primary = RedDark, onPrimary = Color(0xFF3B0907),
    primaryContainer = Color(0xFF7A1C15), onPrimaryContainer = Color(0xFFFFDAD5),
    background = Color(0xFF121212), surface = Color(0xFF121212),
    surfaceContainer = Color(0xFF1E1E1E),
)

@Composable
fun YtSaverTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
