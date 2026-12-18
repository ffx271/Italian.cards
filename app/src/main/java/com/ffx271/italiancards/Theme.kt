package com.ffx271.italiancards

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/**
 * The app's color schemes, each in light and dark. To add one, add an entry here.
 * The saved setting uses the entry's name, so don't rename an entry once it has been released.
 */
enum class ColorChoice(
    val label: String,
    val light: ColorScheme,
    val dark: ColorScheme,
    /** Swaps in the pixel font and window frames from Retro.kt. */
    val retro: Boolean = false,
) {
    Green(
        label = "Green",
        light = colors(
            base = lightColorScheme(),
            background = 0xFFF6F8F5, text = 0xFF191C1A, softText = 0xFF414943, dots = 0xFFB5C1B7,
            row = 0xFFE7EEE7, menu = 0xFFFFFFFF, ruleCard = 0xFFFFFFFF,
            accent = 0xFF2F5D46, onAccent = 0xFFFFFFFF,
            exampleCard = 0xFF2F5D46, onExampleCard = 0xFFFFFFFF,
            highlight = 0xFFF3C66B, button = 0xFFF3C66B, onButton = 0xFF2B1F00,
        ),
        dark = colors(
            base = darkColorScheme(),
            background = 0xFF101512, text = 0xFFE1E6E1, softText = 0xFFBFC9C1, dots = 0xFF4A554D,
            row = 0xFF29332C, menu = 0xFF354038, ruleCard = 0xFF1B221D,
            accent = 0xFFA3D0B5, onAccent = 0xFF0B3723,
            exampleCard = 0xFF244C38, onExampleCard = 0xFFF1F7F2,
            highlight = 0xFFF3C66B, button = 0xFFF3C66B, onButton = 0xFF2B1F00,
        ),
    ),
    Blue(
        label = "Blue",
        light = colors(
            base = lightColorScheme(),
            background = 0xFFF5F8FC, text = 0xFF16202E, softText = 0xFF43506A, dots = 0xFFA9B9D0,
            row = 0xFFE1EBF7, menu = 0xFFFFFFFF, ruleCard = 0xFFFFFFFF,
            accent = 0xFF1F4E8C, onAccent = 0xFFFFFFFF,
            exampleCard = 0xFF1F4E8C, onExampleCard = 0xFFFFFFFF,
            highlight = 0xFFA9D0FF, button = 0xFFFFFFFF, onButton = 0xFF1F4E8C,
        ),
        dark = colors(
            base = darkColorScheme(),
            background = 0xFF0E141D, text = 0xFFE2E8F1, softText = 0xFFB4C0D2, dots = 0xFF46556B,
            row = 0xFF1C2736, menu = 0xFF2B3A50, ruleCard = 0xFF18212E,
            accent = 0xFFA9C8F5, onAccent = 0xFF0B2A52,
            exampleCard = 0xFF1D4274, onExampleCard = 0xFFF1F6FD,
            highlight = 0xFFA9D0FF, button = 0xFFE6EFFB, onButton = 0xFF17396A,
        ),
    ),
    Purple(
        label = "Purple",
        light = colors(
            base = lightColorScheme(),
            background = 0xFFF8F6FA, text = 0xFF241F2C, softText = 0xFF544C60, dots = 0xFFBDB3CA,
            row = 0xFFEBE6F1, menu = 0xFFFFFFFF, ruleCard = 0xFFFFFFFF,
            accent = 0xFF5B4B7A, onAccent = 0xFFFFFFFF,
            exampleCard = 0xFF5B4B7A, onExampleCard = 0xFFFFFFFF,
            highlight = 0xFFDCC4FF, button = 0xFFF1E9FB, onButton = 0xFF43345F,
        ),
        dark = colors(
            base = darkColorScheme(),
            background = 0xFF131017, text = 0xFFE8E3EE, softText = 0xFFC2B9CD, dots = 0xFF574D65,
            row = 0xFF2A2433, menu = 0xFF3A3247, ruleCard = 0xFF1F1A27,
            accent = 0xFFCDBCEE, onAccent = 0xFF35264F,
            exampleCard = 0xFF44375F, onExampleCard = 0xFFF6F2FB,
            highlight = 0xFFDCC4FF, button = 0xFFEADFFA, onButton = 0xFF3B2D56,
        ),
    ),
    Retro(
        label = "Retro",
        light = twoTone(lightColorScheme(), ink = 0xFF000000, paper = 0xFFFFFFFF),
        dark = twoTone(darkColorScheme(), ink = 0xFFFFFFFF, paper = 0xFF000000),
        retro = true,
    ),
}

/** Pure black and white. Retro draws its grays as dot patterns instead. */
private fun twoTone(base: ColorScheme, ink: Long, paper: Long): ColorScheme = colors(
    base = base,
    background = paper, text = ink, softText = ink, dots = ink,
    row = paper, menu = paper, ruleCard = paper,
    accent = ink, onAccent = paper,
    exampleCard = paper, onExampleCard = ink,
    highlight = ink, button = ink, onButton = paper,
)

/** Maps the app's own color names to the Material roles its screens use. */
private fun colors(
    base: ColorScheme,
    background: Long,
    text: Long,
    softText: Long,
    dots: Long,
    row: Long,
    menu: Long,
    ruleCard: Long,
    accent: Long,
    onAccent: Long,
    exampleCard: Long,
    onExampleCard: Long,
    highlight: Long,
    button: Long,
    onButton: Long,
): ColorScheme = base.copy(
    primary = Color(accent), onPrimary = Color(onAccent),
    primaryContainer = Color(exampleCard), onPrimaryContainer = Color(onExampleCard),
    secondaryContainer = Color(row), onSecondaryContainer = Color(text),
    // The highlighted words on an example card, then its Listen button.
    tertiary = Color(highlight),
    tertiaryContainer = Color(button), onTertiaryContainer = Color(onButton),
    background = Color(background), onBackground = Color(text),
    surface = Color(background), onSurface = Color(text),
    onSurfaceVariant = Color(softText), outlineVariant = Color(dots),
    surfaceContainerLowest = Color(ruleCard), surfaceContainerLow = Color(background),
    // Menus, then dialogs.
    surfaceContainer = Color(menu), surfaceContainerHigh = Color(row),
    surfaceContainerHighest = Color(row),
)

@Composable
fun ItalianCardsTheme(
    dark: Boolean = isSystemInDarkTheme(),
    colors: ColorChoice = ColorChoice.Green,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalRetro provides colors.retro) {
        MaterialTheme(
            colorScheme = if (dark) colors.dark else colors.light,
            typography = if (colors.retro) RetroTypography else MaterialTheme.typography,
            content = content,
        )
    }
}

@Composable
fun ThemeChoice.isDark(): Boolean = when (this) {
    ThemeChoice.Light -> false
    ThemeChoice.Dark -> true
    ThemeChoice.SameAsPhone -> isSystemInDarkTheme()
}
