package com.ffx271.italiancards

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

enum class ThemeChoice(val label: String) {
    Light("Light"),
    Dark("Dark"),
    SameAsPhone("Same as device"), // name kept: it is what earlier versions saved
}

/** Choices made in the menu, remembered between launches. */
class AppSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var theme by mutableStateOf(
        prefs.getString(KEY_THEME, null).let { saved -> ThemeChoice.entries.find { it.name == saved } }
            ?: ThemeChoice.SameAsPhone,
    )
        private set

    var colors by mutableStateOf(
        prefs.getString(KEY_COLORS, null).let { saved -> ColorChoice.entries.find { it.name == saved } }
            ?: ColorChoice.Green,
    )
        private set

    /** Whether example cards show the English translation. Hidden by default, as a recall exercise. */
    var showEnglish by mutableStateOf(prefs.getBoolean(KEY_ENGLISH, false))
        private set

    fun chooseShowEnglish(show: Boolean) {
        showEnglish = show
        prefs.edit().putBoolean(KEY_ENGLISH, show).apply()
    }

    fun chooseTheme(choice: ThemeChoice) {
        theme = choice
        prefs.edit().putString(KEY_THEME, choice.name).apply()
    }

    fun chooseColors(choice: ColorChoice) {
        colors = choice
        prefs.edit().putString(KEY_COLORS, choice.name).apply()
    }

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_COLORS = "colors"
        const val KEY_ENGLISH = "show_english"
    }
}

/** False hides the English line on example cards. */
val LocalShowEnglish = staticCompositionLocalOf { false }
