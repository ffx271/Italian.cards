package com.ffx271.italiancards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.drop

/**
 * One line per speaker, each starting with a dash. A line that wraps lines up with the text after the
 * dash, not under the dash.
 */
@Composable
private fun Dialogue(text: String, style: TextStyle, format: (String) -> AnnotatedString) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
        text.lines().forEach { line ->
            Row {
                val dash = line.startsWith("— ")
                if (dash) Text("—", style = style, modifier = Modifier.padding(end = 10.dp))
                Text(format(if (dash) line.removePrefix("— ") else line), style = style)
            }
        }
    }
}

/** A round icon button with a small label under it, for the last example card. */
@Composable
private fun CardControl(icon: Int, label: String, description: String, container: Color, content: Color, onClick: () -> Unit) {
    Column(
        Modifier
            .width(96.dp)
            .clickable(onClick = onClick, role = Role.Button)
            .clearAndSetSemantics { contentDescription = description; role = Role.Button },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(shape = CircleShape, color = container, contentColor = content, modifier = Modifier.size(64.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(28.dp))
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = LocalContentColor.current.copy(alpha = 0.9f),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** One topic: an explanation card, then its examples, all swipeable in both directions. */
@Composable
fun CardsScreen(
    module: Module,
    topic: Topic,
    onListen: (String) -> Unit,
    onCardChanged: (Int) -> Unit,
    onNextTopic: () -> Unit,
    onClose: () -> Unit,
    onShuffle: () -> Unit = {},
    startCard: Int = 0,
) {
    val pager = rememberPagerState(initialPage = startCard) { topic.examples.size + 1 }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.drop(1).collect { onCardChanged(it) } }

    Scaffold { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            TopBar(pager.currentPage, pager.pageCount, onClose)
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 8.dp,
            ) { page ->
                if (page == 0) {
                    ExplanationCard(module, topic, onListen)
                } else {
                    ExampleCard(
                        example = topic.examples[page - 1],
                        number = page,
                        count = topic.examples.size,
                        onListen = onListen,
                        onNextTopic = onNextTopic,
                        onShuffle = onShuffle,
                        onClose = onClose,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TopBar(page: Int, count: Int, onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(8.dp)) {
        IconButton(onClick = onClose) {
            Icon(painterResource(R.drawable.ic_topics), contentDescription = "Back to modules")
        }
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .clearAndSetSemantics { contentDescription = "Card ${page + 1} of $count" },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(count) { i ->
                val on = i == page
                Box(
                    Modifier
                        .height(8.dp)
                        .width(if (on) 24.dp else 8.dp)
                        .background(
                            if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            CircleShape,
                        ),
                )
            }
        }
    }
}

/** A full-height card. */
@Composable
private fun FullCard(color: Color, contentColor: Color, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = color,
        contentColor = contentColor,
        modifier = Modifier.fillMaxSize(),
    ) {
        FillingColumn(Modifier, PaddingValues(24.dp), Arrangement.SpaceBetween, content)
    }
}

/** A column at least as tall as its space, which scrolls when the content is taller. */
@Composable
fun FillingColumn(
    modifier: Modifier,
    padding: PaddingValues,
    arrangement: Arrangement.Vertical,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .padding(padding),
            verticalArrangement = arrangement,
            content = content,
        )
    }
}

/** Matches the numbering in the front page's lesson lists: 1, 2, 3… within the module. */
fun lessonLabel(module: Module, topic: Topic): String {
    val number = module.topics.indexOf(topic) + 1
    return if (module.isSituation) "${module.title}, scene $number" else "Module ${module.id}, topic $number"
}

@Composable
private fun ExplanationCard(module: Module, topic: Topic, onListen: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    FullCard(colors.surfaceContainerLowest, colors.onSurface) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                lessonLabel(module, topic),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )
            val spoken = remember(topic.id) { spokenTable(topic.rows) }
            // The Listen button for the table sits beside the title, so the table keeps its full width.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    topic.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                if (spoken != null) {
                    FilledIconButton(
                        onClick = { onListen(spoken) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            colors.tertiaryContainer,
                            colors.onTertiaryContainer,
                        ),
                        modifier = Modifier.padding(start = 12.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_speaker), contentDescription = "Listen to the table")
                    }
                }
            }
            Text(emphasised(topic.body, Bold), style = MaterialTheme.typography.bodyLarge, fontSize = 18.sp, lineHeight = 26.sp)
            RuleTable(topic.rows)
            if (topic.note.isNotEmpty()) {
                Text(
                    emphasised(topic.note, Bold),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Text(
            "Swipe for examples",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp),
        )
    }
}

@Composable
fun RuleTable(rows: List<List<String>>) {
    val columns = rows.first().size
    // Give longer columns more room, within limits so no column gets squeezed.
    val weights = List(columns) { c -> rows.maxOf { it[c].replace("*", "").length }.coerceIn(7, 16).toFloat() }
    val style = MaterialTheme.typography.bodyLarge
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // Each column is at least as wide as its longest word, so a word is never split over two lines.
    val longestWords = remember(rows, style, density) {
        List(columns) { c ->
            rows.maxOf { row ->
                val text = emphasised(row[c], Bold)
                Regex("""\S+""").findAll(text.text).maxOfOrNull { word ->
                    measurer.measure(text.subSequence(word.range.first, word.range.last + 1), style, softWrap = false).size.width
                } ?: 0
            }.toFloat()
        }
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            val gap = 12.dp
            val widths = with(density) {
                val available = constraints.maxWidth - gap.toPx() * (columns - 1)
                columnWidths(available, weights, longestWords).map { it.toDp() }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row -> RuleRow(row, widths, gap, Bold) }
            }
        }
    }
}

@Composable
private fun RuleRow(row: List<String>, widths: List<Dp>, gap: Dp, mark: SpanStyle) {
    // Read each row as one item in TalkBack.
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        row.forEachIndexed { c, cell ->
            Text(
                emphasised(cell, mark),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.width(widths[c]),
            )
        }
    }
}

@Composable
private fun ExampleCard(
    example: Example,
    number: Int,
    count: Int,
    onListen: (String) -> Unit,
    onNextTopic: () -> Unit,
    onShuffle: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val soft = colors.onPrimaryContainer.copy(alpha = 0.85f)
    FullCard(colors.primaryContainer, colors.onPrimaryContainer) {
        Text("Example $number of $count", style = MaterialTheme.typography.labelLarge, color = soft)
        Column(
            modifier = Modifier.padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val mark = SpanStyle(color = colors.tertiary)
            if ('\n' in example.italian) {
                // A dialogue runs to several lines, so it gets a smaller size and one line per speaker.
                Dialogue(example.italian, MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium)) {
                    emphasised(it, mark, ITALIAN)
                }
            } else {
                Text(
                    emphasised(example.italian, mark, ITALIAN),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (LocalShowEnglish.current) {
                val style = MaterialTheme.typography.titleLarge.copy(color = soft)
                if ('\n' in example.english) Dialogue(example.english, style) { AnnotatedString(it) }
                else Text(example.english, style = style)
            }
            Button(
                onClick = { onListen(example.spoken) },
                colors = ButtonDefaults.buttonColors(colors.tertiaryContainer, colors.onTertiaryContainer),
                modifier = Modifier.heightIn(min = 56.dp),
            ) {
                Icon(painterResource(R.drawable.ic_speaker), contentDescription = null, Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text("Listen", style = MaterialTheme.typography.titleMedium)
            }
            Text(example.why, style = MaterialTheme.typography.bodyLarge)
        }
        if (number == count) {
            // Music-player style controls: back to the topic lists, shuffle, and skip to the next topic.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                val quiet = colors.onPrimaryContainer.copy(alpha = 0.16f)
                CardControl(R.drawable.ic_topics, "Topics", "Topics", quiet, colors.onPrimaryContainer, onClose)
                CardControl(R.drawable.ic_shuffle, "Shuffle", "Random topic", quiet, colors.onPrimaryContainer, onShuffle)
                CardControl(R.drawable.ic_skip_next, "Next topic", "Next topic", colors.onPrimaryContainer, colors.primaryContainer, onNextTopic)
            }
        } else {
            Text(
                "Swipe for the next one",
                style = MaterialTheme.typography.bodyMedium,
                color = soft,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

val ITALIAN = LocaleList("it-IT")
private val Bold = SpanStyle(fontWeight = FontWeight.Bold)

/** Shows *marked* words in the style [mark]. [padded] adds a little space inside a colored background. */
fun emphasised(
    text: String,
    mark: SpanStyle,
    locale: LocaleList? = null,
    padded: Boolean = false,
): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(localeList = locale)) {
        text.split("*").forEachIndexed { i, part ->
            when {
                i % 2 == 0 -> append(part)
                padded -> withStyle(mark) { append("\u00A0$part\u00A0") }
                else -> withStyle(mark) { append(part) }
            }
        }
    }
}
