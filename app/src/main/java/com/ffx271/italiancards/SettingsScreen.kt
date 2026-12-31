package com.ffx271.italiancards

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.size
import android.provider.Settings
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private const val SAMPLE = "Ciao! Andiamo a prendere un caffè?"

/** Every setting on one page. Each choice applies straight away. */
@Composable
fun SettingsScreen(
    course: List<Module>,
    settings: AppSettings,
    speaker: Speaker,
    progress: Progress,
    onClose: () -> Unit,
) {
    // Kept here so the page doesn't jump when the color scheme swaps the layout around it.
    val scroll = rememberScrollState()
    Scaffold { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            Row(Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = "Back to modules")
                }
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(start = 4.dp).semantics { heading() },
                )
            }
            SettingsList(course, settings, speaker, progress, scroll, PaddingValues(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun SettingsList(
    course: List<Module>,
    settings: AppSettings,
    speaker: Speaker,
    progress: Progress,
    scroll: ScrollState,
    padding: PaddingValues,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll).padding(padding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SettingsSection("Theme") {
            Choices(ThemeChoice.entries, settings.theme, { it.label }, settings::chooseTheme)
        }
        SettingsSection("Color Scheme") {
            Choices(ColorChoice.entries, settings.colors, { it.label }, settings::chooseColors)
        }
        SettingsSection("English translation") {
            Choices(listOf(false, true), settings.showEnglish, { if (it) "Show" else "Hide" }, settings::chooseShowEnglish)
        }
        SettingsSection("Voice") {
            Column(Modifier.padding(vertical = 8.dp)) { VoiceChoices(speaker) }
        }
        SettingsSection("Progress") {
            Column(Modifier.padding(vertical = 8.dp)) { ProgressSettings(course, progress) }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), content = content)
        }
    }
}

@Composable
private fun <T> Choices(options: List<T>, selected: T, label: (T) -> String, onChoose: (T) -> Unit) {
    Column(Modifier.selectableGroup()) {
        options.forEach { option ->
            ChoiceRow(label(option), selected = option == selected) { onChoose(option) }
        }
    }
}

@Composable
private fun ProgressSettings(course: List<Module>, progress: Progress) {
    val opened = course.sumOf(progress::openedIn)
    var resetting by rememberSaveable { mutableStateOf(false) }
    Text(
        if (opened == 0) "You haven't opened any topics yet."
        else "You've opened $opened of ${course.sumOf { it.topics.size }} topics.",
        Modifier.padding(horizontal = 12.dp),
    )
    if (opened > 0) {
        TextButton(onClick = { resetting = true }) { Text("Reset progress") }
    }
    if (resetting) ResetDialog(course, progress) { resetting = false }
}

/** Nothing is chosen at first, so a stray tap can't reset anything. */
@Composable
private fun ResetDialog(course: List<Module>, progress: Progress, onDismiss: () -> Unit) {
    var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
    val started = course.filter { progress.openedIn(it) > 0 }
    AppDialog(
        title = "Reset progress",
        confirm = "Reset",
        onDismiss = onDismiss,
        onConfirm = {
            progress.reset(if (chosen == ALL_MODULES) course else course.filter { it.id == chosen })
            onDismiss()
        },
        confirmEnabled = chosen != null,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Choose what to start over. This can't be undone.")
            Column(Modifier.padding(top = 8.dp).selectableGroup()) {
                started.forEach { module ->
                    ChoiceRow(
                        label = module.title,
                        detail = "${progress.openedIn(module)} of ${module.topics.size}",
                        selected = chosen == module.id,
                    ) { chosen = module.id }
                }
                ChoiceRow("All modules", selected = chosen == ALL_MODULES) { chosen = ALL_MODULES }
            }
        }
    }
}

private const val ALL_MODULES = 0

/** The Italian voices on this device. Tapping one plays a sample and saves it. */
@Composable
fun VoiceChoices(speaker: Speaker) {
    val context = LocalContext.current
    val inset = Modifier.padding(horizontal = 12.dp)
    when {
        speaker.state == SpeechState.Unavailable -> Text(
            "No Italian voice found. Install Italian voice data in your device's text-to-speech settings, " +
                "then come back.",
            inset,
        )
        speaker.state == SpeechState.Starting -> Text("Getting the voices ready…", inset)
        speaker.voices.isEmpty() -> Text("Your device will use its standard Italian voice.", inset)
        else -> Column {
            Text("Tap a voice to hear it. Your last choice is saved.", inset)
            Column(Modifier.padding(top = 8.dp).selectableGroup()) {
                speaker.voices.forEachIndexed { i, voice ->
                    ChoiceRow(
                        label = "Voice ${i + 1}",
                        detail = if (voice.needsInternet) "Needs internet" else null,
                        selected = voice.id == speaker.chosenVoice,
                    ) {
                        speaker.choose(voice.id)
                        speaker.speak(SAMPLE, voice.id)
                    }
                }
            }
        }
    }
    Text(
        "The speech engine, its voices and downloads are set in your device's text-to-speech settings.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = inset.padding(top = 12.dp),
    )
    TextButton(
        onClick = {
            speaker.visitingSettings()
            openSpeechSettings(context)
        },
        modifier = Modifier.padding(horizontal = 0.dp),
    ) {
        Text("Text-to-speech settings")
        Icon(painterResource(R.drawable.ic_open_in_new), contentDescription = null, Modifier.padding(start = 8.dp).size(18.dp))
    }
}

/**
 * Opens the device's text-to-speech settings. Where they live varies (Pixel: Accessibility, Samsung:
 * General management or Accessibility), so this asks Android for the page directly, and falls back to
 * Accessibility, then to Settings itself.
 */
private fun openSpeechSettings(context: Context) {
    val pages = listOf(
        Intent(TTS_SETTINGS),
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )
    pages.firstOrNull { runCatching { context.startActivity(it) }.isSuccess }
}

const val TTS_SETTINGS = "com.android.settings.TTS_SETTINGS"

@Composable
private fun ChoiceRow(label: String, selected: Boolean, detail: String? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(horizontal = 12.dp))

        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}
