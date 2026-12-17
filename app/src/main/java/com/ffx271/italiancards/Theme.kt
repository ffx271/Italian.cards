package com.ffx271.italiancards

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// primaryContainer is the example card; tertiary is the highlight and Listen button on it.
private val Light = lightColorScheme(
    primary = Color(0xFF2F5D46), onPrimary = Color.White,
    primaryContainer = Color(0xFF2F5D46), onPrimaryContainer = Color.White,
    secondaryContainer = Color(0xFFE7EEE7), onSecondaryContainer = Color(0xFF191C1A),
    tertiary = Color(0xFFF3C66B), onTertiary = Color(0xFF2B1F00),
    background = Color(0xFFF6F8F5), onBackground = Color(0xFF191C1A),
    surface = Color(0xFFF6F8F5), onSurface = Color(0xFF191C1A),
    onSurfaceVariant = Color(0xFF414943), outlineVariant = Color(0xFFB5C1B7),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF0F4EF),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFE7EEE7),
    surfaceContainerHighest = Color(0xFFDEE7DF),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA3D0B5), onPrimary = Color(0xFF0B3723),
    primaryContainer = Color(0xFF244C38), onPrimaryContainer = Color(0xFFF1F7F2),
    secondaryContainer = Color(0xFF29332C), onSecondaryContainer = Color(0xFFE1E6E1),
    tertiary = Color(0xFFF3C66B), onTertiary = Color(0xFF2B1F00),
    background = Color(0xFF101512), onBackground = Color(0xFFE1E6E1),
    surface = Color(0xFF101512), onSurface = Color(0xFFE1E6E1),
    onSurfaceVariant = Color(0xFFBFC9C1), outlineVariant = Color(0xFF4A554D),
    surfaceContainerLowest = Color(0xFF1B221D), surfaceContainerLow = Color(0xFF1B221D),
    surfaceContainer = Color(0xFF354038), surfaceContainerHigh = Color(0xFF29332C),
    surfaceContainerHighest = Color(0xFF354038),
)

@Composable
fun ItalianCardsTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}

@Composable
fun ThemeChoice.isDark(): Boolean = when (this) {
    ThemeChoice.Light -> false
    ThemeChoice.Dark -> true
    ThemeChoice.SameAsPhone -> isSystemInDarkTheme()
}
