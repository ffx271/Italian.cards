package com.ffx271.italiancards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/** The gray desktop behind every window, with plain strips behind the phone's own bars. */
@Composable
fun RetroDesktop(content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    CompositionLocalProvider(
        LocalContentColor provides colors.onSurface,
        LocalTextStyle provides MaterialTheme.typography.bodyLarge,
    ) {
        Column(Modifier.fillMaxSize().stipple(dark = true)) {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(colors.surface)
                    .lineBelow(),
            )
            Column(
                Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                content = content,
            )
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                    .background(colors.surface),
            )
        }
    }
}

val WindowMargin = PaddingValues(start = 12.dp, top = 16.dp, end = 16.dp, bottom = 20.dp)

@Composable
fun RetroHomeScreen(
    course: List<Module>,
    openedIn: (Module) -> Int,
    resume: Resume?,
    onResume: (Resume) -> Unit,
    onModule: (Module) -> Unit,
    onSurprise: () -> Unit,
    menu: @Composable () -> Unit,
) {
    RetroDesktop {
        RetroWindow("Choose a module", Modifier.weight(1f).padding(WindowMargin), right = menu) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 12.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (resume != null) item { RetroContinueCard(resume) { onResume(resume) } }
                items(course, key = { it.id }) { module -> RetroModuleRow(module, openedIn(module)) { onModule(module) } }
            }
            Spacer(Modifier.fillMaxWidth().height(2.dp).lineBelow())
            RetroDefaultButton(
                onClick = onSurprise,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp),
            ) {
                RetroIcon(RetroIcon.Die, contentDescription = null)
                Text("Surprise me", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Solid ink, so it stands out from the modules below it. */
@Composable
private fun RetroContinueCard(resume: Resume, onClick: () -> Unit) {
    val type = MaterialTheme.typography
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .retroSolid(corner = 6)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text("Continue", style = type.bodyMedium)
            Text(resume.title, style = type.titleLarge)
            Text(resume.detail, style = type.bodyMedium)
        }
    }
}

@Composable
private fun RetroModuleRow(module: Module, opened: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .retroBox(corner = 6, shadow = 1)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A solid disc: the border is as thick as the radius.
        Box(Modifier.size(36.dp).retroBox(corner = 9, border = 9), contentAlignment = Alignment.Center) {
            Text("${module.id}", style = MaterialTheme.typography.titleMedium, color = colors.surface)
        }
        Column {
            ModuleTitle(module, opened, colors.onSurface)
            Text(module.summary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun RetroCardsScreen(
    module: Module,
    topic: Topic,
    pager: PagerState,
    onListen: (Example) -> Unit,
    onNextTopic: () -> Unit,
    onClose: () -> Unit,
) {
    RetroDesktop {
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            RetroWindow(
                title = if (page == 0) lessonLabel(module, topic) else "Example $page of ${topic.examples.size}",
                modifier = Modifier.fillMaxSize().padding(WindowMargin),
                left = {
                    IconButton(onClick = onClose) {
                        RetroIcon(RetroIcon.CloseBox, contentDescription = "Back to modules")
                    }
                },
            ) {
                if (page == 0) {
                    RetroExplanation(topic, pager.pageCount)
                } else {
                    RetroExample(topic.examples[page - 1], page, pager.pageCount, onListen, onNextTopic, onClose)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.RetroExplanation(topic: Topic, count: Int) {
    val underlined = SpanStyle(textDecoration = TextDecoration.Underline)
    FillingColumn(Modifier.weight(1f), PaddingValues(20.dp), Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                topic.title,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(emphasised(topic.body, underlined), style = MaterialTheme.typography.bodyLarge)
            RuleTable(topic.rows)
            if (topic.note.isNotEmpty()) {
                Text(emphasised(topic.note, underlined), style = MaterialTheme.typography.bodyLarge)
            }
        }
        RetroFooter(0, count, "Swipe for examples", Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp))
    }
}

@Composable
private fun ColumnScope.RetroExample(
    example: Example,
    page: Int,
    count: Int,
    onListen: (Example) -> Unit,
    onNextTopic: () -> Unit,
    onClose: () -> Unit,
) {
    val last = page == count - 1
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .stipple(dark = false)
            .padding(start = 18.dp, top = 18.dp, end = 20.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FillingColumn(
            Modifier.weight(1f).fillMaxWidth().retroBox(corner = 8, shadow = 2).padding(2.dp),
            PaddingValues(18.dp),
            Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier) // Keeps the example centered when there are buttons below it.
            RetroExampleText(example, onListen)
            if (last) {
                Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    RetroDefaultButton(onClick = onNextTopic, modifier = Modifier.fillMaxWidth()) {
                        Text("Next topic", style = MaterialTheme.typography.titleMedium)
                    }
                    RetroButton(onClick = onClose, modifier = Modifier.padding(end = 4.dp, bottom = 4.dp).fillMaxWidth()) {
                        Text("Back to modules", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                Spacer(Modifier)
            }
        }
        RetroFooter(
            page,
            count,
            if (last) null else "Swipe for the next one",
            Modifier.retroBox(corner = 4).padding(horizontal = 20.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun RetroExampleText(example: Example, onListen: (Example) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            // The highlight is inverted, like selected text.
            emphasised(
                example.italian,
                SpanStyle(color = colors.surface, background = colors.onSurface),
                ITALIAN,
                padded = true,
            ),
            // Long sentences are a little smaller, to keep Listen on screen.
            style = if (example.spoken.length > 45) type.headlineMedium else type.displaySmall,
        )
        if (LocalShowEnglish.current) Text(example.english, style = type.titleLarge)
        RetroButton(onClick = { onListen(example) }) {
            RetroIcon(RetroIcon.Speaker, contentDescription = null)
            Text("Listen", style = type.titleMedium)
        }
        Text(example.why, style = type.bodyLarge)
    }
}

@Composable
private fun RetroFooter(page: Int, count: Int, hint: String?, modifier: Modifier) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RetroDots(page, count)
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium)
    }
}
