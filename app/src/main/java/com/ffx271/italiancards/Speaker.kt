package com.ffx271.italiancards

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class SpeechState { Starting, Ready, Unavailable }

data class VoiceOption(val id: String, val needsInternet: Boolean)

/** Speaks Italian with the device's own speech engine and remembers the chosen voice. */
class Speaker(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("speech", Context.MODE_PRIVATE)
    private var engine: TextToSpeech? = null
    private var engineVoices: Map<String, Voice> = emptyMap()

    var state by mutableStateOf(SpeechState.Starting)
        private set
    var voices by mutableStateOf<List<VoiceOption>>(emptyList())
        private set
    var chosenVoice by mutableStateOf(prefs.getString(KEY_VOICE, null))
        private set

    /** Set when the user goes to the device's speech settings, so the voices are read again on return. */
    private var settingsVisited = false

    init { connect() }

    fun visitingSettings() { settingsVisited = true }

    /** Also called when the user returns to the app, in case they just installed a voice or changed engine. */
    fun connect() {
        if (engine != null && state != SpeechState.Unavailable && !settingsVisited) return
        settingsVisited = false
        engine?.shutdown()
        state = SpeechState.Starting
        engine = TextToSpeech(appContext) { status -> onEngineReady(status) }
    }

    private fun onEngineReady(status: Int) {
        val tts = engine
        if (status != TextToSpeech.SUCCESS || tts == null ||
            tts.setLanguage(ITALIAN) < TextToSpeech.LANG_AVAILABLE
        ) {
            state = SpeechState.Unavailable
            return
        }
        tts.setSpeechRate(0.9f)
        // Some engines return null or throw here; the default Italian voice still works.
        engineVoices = runCatching { tts.voices }.getOrNull().orEmpty()
            .filter { it.locale.language == "it" }
            .filterNot { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in it.features.orEmpty() }
            .associateBy { it.name }
        voices = engineVoices.values
            .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.name }))
            .map { VoiceOption(it.name, it.isNetworkConnectionRequired) }
        state = SpeechState.Ready
    }

    /** True until the user has picked between several voices. */
    val needsVoiceChoice: Boolean
        get() = voices.size > 1 && voices.none { it.id == chosenVoice }

    fun choose(id: String) {
        chosenVoice = id
        prefs.edit().putString(KEY_VOICE, id).apply()
    }

    fun speak(text: String, voiceId: String? = chosenVoice) {
        val tts = engine ?: return
        engineVoices[voiceId]?.let { tts.setVoice(it) }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "example")
    }

    fun stop() { engine?.stop() }

    fun shutdown() {
        engine?.shutdown()
        engine = null
    }

    private companion object {
        const val KEY_VOICE = "voice"
        val ITALIAN: java.util.Locale = java.util.Locale.ITALY
    }
}
