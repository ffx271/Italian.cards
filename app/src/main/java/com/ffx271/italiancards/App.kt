package com.ffx271.italiancards

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private const val SAMPLE = "Ciao! Andiamo a prendere un caffè?"

@Composable
fun ItalianCardsApp(course: List<Module>, speaker: Speaker, settings: AppSettings) {
    var topicId by rememberSaveable { mutableStateOf<String?>(null) }
    var seen by rememberSaveable { mutableStateOf(listOf<String>()) }
    var pickingVoice by rememberSaveable { mutableStateOf(false) }
    var pickingTheme by rememberSaveable { mutableStateOf(false) }
    var pickingColors by rememberSaveable { mutableStateOf(false) }
    var showingAbout by rememberSaveable { mutableStateOf(false) }

    val module = course.find { m -> m.topics.any { it.id == topicId } }
    val topic = module?.topics?.find { it.id == topicId }

    fun open(m: Module) {
        val ids = m.topics.map { it.id }.toSet()
        // Every topic in this module has been shown: start a new round.
        val round = if (seen.containsAll(ids)) seen - ids else seen
        val next = pickTopic(m, round.toSet(), topicId)
        seen = round + next.id
        topicId = next.id
        speaker.stop()
    }

    fun goHome() {
        speaker.stop()
        topicId = null
    }

    if (module == null || topic == null) {
        HomeScreen(
            course = course,
            onModule = ::open,
            onSurprise = { open(course.random()) },
            onTheme = { pickingTheme = true },
            onColors = { pickingColors = true },
            onVoice = { pickingVoice = true },
            onAbout = { showingAbout = true },
        )
    } else {
        BackHandler { goHome() }
        key(topic.id) {
            CardsScreen(
                module = module,
                topic = topic,
                onListen = { example ->
                    if (speaker.state != SpeechState.Ready || speaker.needsVoiceChoice) {
                        pickingVoice = true
                    } else {
                        speaker.speak(example.spoken)
                    }
                },
                onCardChanged = speaker::stop,
                onNextTopic = { open(module) },
                onClose = ::goHome,
            )
        }
    }

    if (pickingTheme) {
        ChoiceDialog(
            title = "Choose a theme",
            options = ThemeChoice.entries,
            selected = settings.theme,
            label = { it.label },
            onChoose = settings::chooseTheme,
            onDismiss = { pickingTheme = false },
        )
    }
    if (pickingColors) {
        ChoiceDialog(
            title = "Choose a color scheme",
            options = ColorChoice.entries,
            selected = settings.colors,
            label = { it.label },
            onChoose = settings::chooseColors,
            onDismiss = { pickingColors = false },
        )
    }
    if (showingAbout) AboutDialog { showingAbout = false }

    if (pickingVoice) {
        VoiceDialog(speaker) {
            speaker.stop()
            pickingVoice = false
        }
    }
}

@Composable
private fun HomeScreen(
    course: List<Module>,
    onModule: (Module) -> Unit,
    onSurprise: () -> Unit,
    onTheme: () -> Unit,
    onColors: () -> Unit,
    onVoice: () -> Unit,
    onAbout: () -> Unit,
) {
    val menu = @Composable { HomeMenu(onTheme, onColors, onVoice, onAbout) }
    if (LocalRetro.current) {
        RetroHomeScreen(course, onModule, onSurprise, menu)
        return
    }
    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onSurprise,
                // Material hides the button's text from screen readers, so the icon carries the label.
                icon = { Icon(painterResource(R.drawable.ic_shuffle), contentDescription = "Surprise me") },
                text = { Text("Surprise me") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Choose a module",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    menu()
                }
            }
            items(course, key = { it.id }) { module -> ModuleRow(module) { onModule(module) } }
        }
    }
}

/** The front page menu. Add new options here. */
@Composable
private fun HomeMenu(
    onTheme: () -> Unit,
    onColors: () -> Unit,
    onVoice: () -> Unit,
    onAbout: () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val retro = LocalRetro.current
    Box {
        IconButton(onClick = { open = true }) {
            if (retro) {
                RetroIcon(RetroIcon.Menu, contentDescription = "Menu")
            } else {
                Icon(painterResource(R.drawable.ic_menu), contentDescription = "Menu")
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = if (retro) RectangleShape else MenuDefaults.shape,
            border = if (retro) BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) else null,
        ) {
            listOf(
                "Theme" to onTheme,
                "Color Scheme" to onColors,
                "Voice" to onVoice,
                "About" to onAbout,
            ).forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        open = false
                        action()
                    },
                )
            }
        }
    }
}

/** Every dialog in the app. [extra] is an optional second button: its label and action. */
@Composable
private fun AppDialog(
    title: String,
    confirm: String,
    onDismiss: () -> Unit,
    extra: Pair<String, () -> Unit>? = null,
    content: @Composable () -> Unit,
) {
    if (LocalRetro.current) {
        RetroDialog(
            title = title,
            onDismiss = onDismiss,
            buttons = {
                if (extra != null) RetroButton(onClick = extra.second) { Text(extra.first) }
                RetroDefaultButton(onClick = onDismiss) { Text(confirm) }
            },
            content = { content() },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = content,
        confirmButton = { TextButton(onClick = onDismiss) { Text(confirm) } },
        dismissButton = extra?.let { (label, action) -> { TextButton(onClick = action) { Text(label) } } },
    )
}

/** Pick one of a few options. Each choice applies straight away. */
@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onChoose: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(title, confirm = "Done", onDismiss = onDismiss) {
        Column(Modifier.selectableGroup()) {
            options.forEach { option ->
                ChoiceRow(label(option), selected = option == selected) { onChoose(option) }
            }
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AppDialog(stringResource(R.string.app_name), confirm = "Close", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AboutRow("Version", BuildConfig.VERSION_NAME)
            AboutRow("Built", BuildConfig.BUILD_DATE)
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(96.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ModuleRow(module: Module, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("${module.id}", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(module.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    module.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun VoiceDialog(speaker: Speaker, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val unavailable = speaker.state == SpeechState.Unavailable
    AppDialog(
        title = if (unavailable) "No Italian voice found" else "Choose a voice",
        confirm = if (unavailable) "Close" else "Done",
        onDismiss = onDismiss,
        extra = if (!unavailable) null else {
            "Open settings" to {
                runCatching { context.startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
                onDismiss()
            }
        },
    ) {
        when {
            unavailable -> Text(
                "Install Italian voice data in your phone's text-to-speech settings, then come back.",
            )
            speaker.state == SpeechState.Starting -> Text("Getting the voices ready…")
            speaker.voices.isEmpty() -> Text("Your phone will use its standard Italian voice.")
            else -> Column {
                Text("Tap a voice to hear it. Your last choice is saved.")
                LazyColumn(Modifier.padding(top = 8.dp).selectableGroup()) {
                    items(speaker.voices, key = { it.id }) { voice ->
                        ChoiceRow(
                            label = "Voice ${speaker.voices.indexOf(voice) + 1}",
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
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, detail: String? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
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
