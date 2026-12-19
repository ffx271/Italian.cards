package com.ffx271.italiancards

import android.content.Context
import android.content.Intent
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
fun SettingsScreen(settings: AppSettings, speaker: Speaker, onClose: () -> Unit) {
    // Kept here so the page doesn't jump when the color scheme swaps the layout around it.
    val scroll = rememberScrollState()
    if (LocalRetro.current) {
        RetroDesktop {
            RetroWindow(
                title = "Settings",
                modifier = Modifier.weight(1f).padding(WindowMargin),
                left = {
                    IconButton(onClick = onClose) {
                        RetroIcon(RetroIcon.CloseBox, contentDescription = "Back to modules")
                    }
                },
            ) {
                SettingsList(settings, speaker, scroll, PaddingValues(16.dp))
            }
        }
        return
    }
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
            SettingsList(settings, speaker, scroll, PaddingValues(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun SettingsList(settings: AppSettings, speaker: Speaker, scroll: ScrollState, padding: PaddingValues) {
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
        SettingsSection("Voice") {
            Column(Modifier.padding(vertical = 8.dp)) { VoiceChoices(speaker) }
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
        if (LocalRetro.current) {
            Column(
                Modifier.fillMaxWidth().retroBox(corner = 4).padding(horizontal = 14.dp, vertical = 4.dp),
                content = content,
            )
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), content = content)
            }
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

/** The Italian voices on this phone. Tapping one plays a sample and saves it. */
@Composable
fun VoiceChoices(speaker: Speaker) {
    val context = LocalContext.current
    val inset = if (LocalRetro.current) Modifier else Modifier.padding(horizontal = 12.dp)
    when {
        speaker.state == SpeechState.Unavailable -> Column {
            Text(
                "No Italian voice found. Install Italian voice data in your phone's text-to-speech settings, " +
                    "then come back.",
                inset,
            )
            TextButton(onClick = { openSpeechSettings(context) }) { Text("Open settings") }
        }
        speaker.state == SpeechState.Starting -> Text("Getting the voices ready…", inset)
        speaker.voices.isEmpty() -> Text("Your phone will use its standard Italian voice.", inset)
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
}

private fun openSpeechSettings(context: Context) {
    runCatching { context.startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, detail: String? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (LocalRetro.current) {
            val icon = if (selected) RetroIcon.RadioOn else RetroIcon.RadioOff
            RetroIcon(icon, contentDescription = null, Modifier.padding(end = 14.dp))
        } else {
            RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(horizontal = 12.dp))
        }
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}
