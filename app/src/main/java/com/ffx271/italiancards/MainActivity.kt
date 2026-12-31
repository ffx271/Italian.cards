package com.ffx271.italiancards

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect

class MainActivity : ComponentActivity() {
    private lateinit var speaker: Speaker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        speaker = Speaker(this)
        val course = loadCourse(this)
        val settings = AppSettings(this)
        val progress = Progress(this)
        setContent {
            val dark = settings.theme.isDark()
            // Keep the status bar icons readable when the app's theme differs from the device's.
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            ItalianCardsTheme(dark, settings.colors) { ItalianCardsApp(course, speaker, settings, progress) }
        }
    }

    override fun onStart() {
        super.onStart()
        speaker.connect()
    }

    override fun onStop() {
        speaker.stop()
        super.onStop()
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }
}
