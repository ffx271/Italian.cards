package com.ffx271.italiancards

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.alpha
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The app's screens. On a tablet they sit in a centered column, so cards and tables don't stretch. */
@Composable
fun ItalianCardsApp(course: List<Module>, speaker: Speaker, settings: AppSettings, progress: Progress) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxHeight()) {
                AppScreens(course, speaker, settings, progress)
            }
        }
    }
}

/** About one and a half phone widths. Phones are narrower, so they are unaffected. */
val MAX_CONTENT_WIDTH = 640.dp

@Composable
private fun AppScreens(course: List<Module>, speaker: Speaker, settings: AppSettings, progress: Progress) {
    var topicId by rememberSaveable { mutableStateOf<String?>(null) }
    var startCard by rememberSaveable { mutableStateOf(0) }
    var inSettings by rememberSaveable { mutableStateOf(false) }
    var pickingVoice by rememberSaveable { mutableStateOf(false) }
    var showingAbout by rememberSaveable { mutableStateOf(false) }
    // Which side of the front page switch is showing. Kept here so it survives a visit to the cards.
    var situations by rememberSaveable { mutableStateOf(false) }
    // The module whose lesson list is open on the front page, if any.
    var listing by rememberSaveable { mutableStateOf<Int?>(null) }

    val module = course.find { m -> m.topics.any { it.id == topicId } }
    val topic = module?.topics?.find { it.id == topicId }

    fun open(m: Module) {
        val ids = m.topics.map { it.id }.toSet()
        // Every topic in this module has been shown: start a new round.
        val round = if (progress.seen.containsAll(ids)) progress.seen - ids else progress.seen
        val next = pickTopic(m, round, topicId ?: progress.last?.topicId)
        progress.openTopic(next.id, round + next.id)
        startCard = 0
        topicId = next.id
        speaker.stop()
    }

    /** Opens one chosen topic, from a module's lesson list. */
    fun openLesson(t: Topic) {
        progress.openTopic(t.id, progress.seen + t.id)
        startCard = 0
        topicId = t.id
        speaker.stop()
    }

    /** Reopens the last topic viewed, on the card where the user left it, ticked or not. */
    fun resume(r: Resume) {
        situations = r.module.isSituation
        startCard = r.card
        topicId = r.topic.id
    }

    fun goHome() {
        speaker.stop()
        topicId = null
        inSettings = false
    }

    if (inSettings) {
        BackHandler { goHome() }
        SettingsScreen(course, settings, speaker, progress, onClose = ::goHome)
    } else if (module == null || topic == null) {
        HomeScreen(
            course = course,
            openedIn = progress::openedIn,
            resume = findResume(course, progress.last),
            onResume = ::resume,
            firstUnchecked = firstUnchecked(course, situations, progress.opened),
            onFirstUnchecked = ::openLesson,
            onCheck = progress::setChecked,
            onModule = ::open,
            listing = listing,
            onToggleLessons = { m -> listing = if (listing == m.id) null else m.id },
            isOpened = { it.id in progress.opened },
            onLesson = ::openLesson,
            situations = situations,
            onSection = { situations = it },
            onSurprise = { open(course.filter { it.isSituation == situations }.random()) },
            onSettings = { inSettings = true },
            onAbout = { showingAbout = true },
        )
    } else {
        BackHandler { goHome() }
        key(topic.id) {
            CompositionLocalProvider(LocalShowEnglish provides settings.showEnglish) {
                CardsScreen(
                    module = module,
                    topic = topic,
                    startCard = startCard,
                    onListen = { text ->
                        if (speaker.state != SpeechState.Ready || speaker.needsVoiceChoice) {
                            pickingVoice = true
                        } else {
                            speaker.speak(text)
                        }
                    },
                    onCardChanged = { card ->
                        speaker.stop()
                        progress.moveTo(topic.id, card)
                    },
                    onNextTopic = { openLesson(nextTopic(course, topic)) },
                    onShuffle = { open(course.filter { it.isSituation == module.isSituation }.random()) },
                    onClose = ::goHome,
                )
            }
        }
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
    openedIn: (Module) -> Int,
    resume: Resume?,
    onResume: (Resume) -> Unit,
    firstUnchecked: Pair<Module, Topic>?,
    onFirstUnchecked: (Topic) -> Unit,
    onCheck: (String, Boolean) -> Unit,
    onModule: (Module) -> Unit,
    listing: Int?,
    onToggleLessons: (Module) -> Unit,
    isOpened: (Topic) -> Boolean,
    onLesson: (Topic) -> Unit,
    situations: Boolean,
    onSection: (Boolean) -> Unit,
    onSurprise: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val menu = @Composable { HomeMenu(onSettings, onAbout) }
    // Back on the front page first shows a reminder. A second press within two seconds goes to Android,
    // which leaves the app as usual.
    val snackbar = remember { SnackbarHostState() }
    var leaving by remember { mutableStateOf(false) }
    BackHandler(enabled = !leaving) { leaving = true }
    LaunchedEffect(leaving) {
        if (leaving) {
            val shown = launch { snackbar.showSnackbar(LEAVE_HINT, duration = SnackbarDuration.Indefinite) }
            delay(2000)
            shown.cancel()
            leaving = false
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        // A strip of its own, so the button never covers a module.
        bottomBar = {
            Box(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                ChoicePill(
                    onLast = resume?.let { r -> { onResume(r) } },
                    onNew = firstUnchecked?.let { (_, topic) -> { onFirstUnchecked(topic) } },
                    onRandom = onSurprise,
                )
            }
        },
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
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
            item(key = "sections") { SectionChoice(situations, onSection) }
            items(course.filter { it.isSituation == situations }, key = { it.id }) { module ->
                ModuleRow(
                    module = module,
                    opened = openedIn(module),
                    listing = listing == module.id,
                    isOpened = isOpened,
                    onCheck = onCheck,
                    onClick = { onModule(module) },
                    onToggleLessons = { onToggleLessons(module) },
                    onLesson = onLesson,
                )
            }
        }
    }
}

/** Switches the front page between the grammar modules and the situations. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionChoice(situations: Boolean, onChoose: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        listOf("Grammar" to false, "Situations" to true).forEachIndexed { i, (label, value) ->
            SegmentedButton(
                selected = situations == value,
                onClick = { onChoose(value) },
                shape = SegmentedButtonDefaults.itemShape(i, 2),
            ) { Text(label) }
        }
    }
}

/**
 * Three peer ways into the course, like a music player: resume the last topic seen, skip to the first
 * unticked one, or shuffle. A choice with nowhere to go (nothing seen yet, everything ticked) is dimmed.
 */
@Composable
private fun ChoicePill(onLast: (() -> Unit)?, onNew: (() -> Unit)?, onRandom: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
    ) {
        Row(Modifier.height(56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val divider = @Composable {
                VerticalDivider(Modifier.height(28.dp), color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f))
            }
            PillChoice(R.drawable.ic_history, "Last", "Last seen", onLast)
            divider()
            PillChoice(R.drawable.ic_skip_next, "New", "Something new", onNew)
            divider()
            PillChoice(R.drawable.ic_shuffle, "Random", "Surprise me", onRandom)
        }
    }
}

@Composable
private fun PillChoice(icon: Int, label: String, description: String, onClick: (() -> Unit)?) {
    val enabled = onClick != null
    Row(
        Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, role = Role.Button) { onClick?.invoke() }
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (!enabled) disabled()
            }
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp))
    }
}

/** The front page menu. Add new options here. */
@Composable
private fun HomeMenu(onSettings: () -> Unit, onAbout: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(painterResource(R.drawable.ic_menu), contentDescription = "Menu")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf("Settings" to onSettings, "About" to onAbout).forEach { (label, action) ->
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

/** Every dialog in the app. With [onConfirm], it also gets a Cancel button. */
@Composable
fun AppDialog(
    title: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = content,
        confirmButton = {
            TextButton(onClick = onConfirm ?: onDismiss, enabled = confirmEnabled) { Text(confirm) }
        },
        dismissButton = if (onConfirm == null) null else {
            { TextButton(onClick = onDismiss) { Text("Cancel") } }
        },
    )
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

/** The module's name, with how many of its topics the user has opened. */
@Composable
fun ModuleTitle(module: Module, opened: Int, countColor: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            module.title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).alignByBaseline(),
        )
        Text(
            "$opened of ${module.topics.size}",
            style = MaterialTheme.typography.bodyMedium,
            color = countColor,
            modifier = Modifier
                .alignByBaseline()
                .semantics { contentDescription = "$opened of ${module.topics.size} topics opened" },
        )
    }
}

@Composable
private fun ModuleRow(
    module: Module,
    opened: Int,
    listing: Boolean,
    isOpened: (Topic) -> Boolean,
    onCheck: (String, Boolean) -> Unit,
    onClick: () -> Unit,
    onToggleLessons: () -> Unit,
    onLesson: (Topic) -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
    ) {
      Column {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Tapping the number or icon lists the module's lessons. Tapping anywhere else picks one at random.
            Surface(
                onClick = onToggleLessons,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp).semantics {
                    contentDescription = (if (listing) "Hide lessons in " else "Show lessons in ") + module.title
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val icon = when (module.icon) {
                        "cafe" -> R.drawable.ic_cafe
                        "menu" -> R.drawable.ic_menu_book
                        "money" -> R.drawable.ic_money
                        "hotel" -> R.drawable.ic_hotel
                        "directions" -> R.drawable.ic_directions
                        "people" -> R.drawable.ic_people
                        "plans" -> R.drawable.ic_plans
                        "pharmacy" -> R.drawable.ic_pharmacy
                        "sos" -> R.drawable.ic_sos
                        "shop" -> R.drawable.ic_shop
                        "transport" -> R.drawable.ic_transport
                        else -> null
                    }
                    if (icon != null) {
                        Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp))
                    } else {
                        Text("${module.id}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                ModuleTitle(module, opened, MaterialTheme.colorScheme.primary)
                Text(
                    module.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(listing, enter = expandVertically(), exit = shrinkVertically()) {
            Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
                // Topics are numbered 1, 2, 3… within the module, the same way for grammar and situations.
                module.topics.forEachIndexed { i, topic ->
                    LessonRow(module, i + 1, topic, isOpened(topic), { onCheck(topic.id, it) }) { onLesson(topic) }
                }
            }
        }
      }
    }
}

/** One line in a module's lesson list: its number within the module, the title, and a tick once opened. */
@Composable
private fun LessonRow(
    module: Module,
    number: Int,
    topic: Topic,
    checked: Boolean,
    onCheck: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        // Tapping the number or title opens the topic.
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(40.dp).semantics {
                    contentDescription = if (module.isSituation) "Scene $number" else "Topic $number"
                },
            )
            Spacer(Modifier.width(16.dp))
            Text(topic.title, style = MaterialTheme.typography.bodyLarge)
        }
        // Tapping the circle ticks or unticks the topic.
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheck)
                .semantics { contentDescription = "Done: ${topic.title}" },
            contentAlignment = Alignment.Center,
        ) {
            // A plain tick when seen, and nothing when not. The space can still be tapped to tick it.
            if (checked) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Shown the first time the user taps Listen. After that, the voice is in Settings. */
@Composable
private fun VoiceDialog(speaker: Speaker, onDismiss: () -> Unit) {
    AppDialog("Choose a voice", confirm = "Done", onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) { VoiceChoices(speaker) }
    }
}

const val LEAVE_HINT = "Press back again to leave"
