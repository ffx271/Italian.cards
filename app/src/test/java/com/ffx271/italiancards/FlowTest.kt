package com.ffx271.italiancards

import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.swipeUp
import androidx.compose.runtime.CompositionLocalProvider
import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowTextToSpeech

private const val PHONE = "w390dp-h844dp-420dpi"
private const val SMALL = "w360dp-h640dp-320dpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = PHONE)
@OptIn(ExperimentalRoborazziApi::class)
class FlowTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context = RuntimeEnvironment.getApplication()
    private val course = loadCourse(context)

    private fun shot(name: String) = compose.onRoot().captureRoboImage("build/screens/$name.png")
    private fun startApp() = compose.setContent {
        val settings = remember { AppSettings(context) }
        ItalianCardsTheme(settings.theme.isDark(), settings.colors) {
            ItalianCardsApp(course, remember { Speaker(context) }, settings, remember { Progress(context) })
        }
    }
    private fun swipeOn() { compose.onRoot().performTouchInput { swipeLeft(width * 0.8f, width * 0.2f) }; compose.waitForIdle() }
    private fun card(n: Int) = compose.onNodeWithContentDescription("Card $n of 4").assertIsDisplayed()

    @Test fun walkThroughATopicAndBack() {
        startApp()
        shot("1-home")
        compose.onNodeWithText("Modals and the past").performClick()
        card(1)
        compose.onNodeWithText("Module 5, topic", substring = true).assertIsDisplayed()
        swipeOn(); card(2)
        compose.onRoot().performTouchInput { swipeRight(width * 0.2f, width * 0.8f) }; compose.waitForIdle(); card(1)
        swipeOn(); swipeOn(); swipeOn(); card(4)
        shot("4-last-example")
        // Next topic goes to the one after it in the list.
        val before = Progress(context).last!!.topicId
        val expected = nextTopic(course, course.flatMap { it.topics }.first { it.id == before })
        compose.onNodeWithContentDescription("Next topic").performClick()
        compose.onNodeWithText(expected.title).assertIsDisplayed()
        assertEquals(expected.id, Progress(context).last?.topicId)
        swipeOn(); swipeOn(); swipeOn()
        compose.onNodeWithContentDescription("Random topic").performClick()
        compose.onNodeWithText(", topic ", substring = true).assertIsDisplayed()
        swipeOn(); swipeOn(); swipeOn()
        compose.onNodeWithContentDescription("Topics").performClick()
        compose.onNodeWithText("Choose a module").assertIsDisplayed()
    }

    @Test fun surpriseMeOpensATopicAndCloseReturns() {
        startApp()
        compose.onNodeWithContentDescription("Surprise me").performClick()
        card(1)
        compose.onNodeWithContentDescription("Back to modules").performClick()
        compose.onNodeWithText("Choose a module").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "w360dp-h640dp-night-320dpi") fun menuOnASmallDarkPhone() {
        startApp()
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("About").assertIsDisplayed()
        captureScreenRoboImage("build/screens/small-dark-menu.png")
    }

    @Test fun themeChoiceChangesTheAppAndIsRemembered() {
        val settings = AppSettings(context)
        assertEquals(ThemeChoice.SameAsPhone, settings.theme)
        var background = Color.Unspecified
        compose.setContent {
            ItalianCardsTheme(settings.theme.isDark()) {
                background = MaterialTheme.colorScheme.background
                ItalianCardsApp(course, remember { Speaker(context) }, settings, remember { Progress(context) })
            }
        }
        compose.waitForIdle()
        val light = background
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Same as device").assertIsSelected()
        compose.onNodeWithText("Dark").performClick()
        compose.onNodeWithText("Dark").assertIsSelected()
        captureScreenRoboImage("build/screens/settings-dark.png")
        assertTrue(background != light)
        assertEquals(ThemeChoice.Dark, AppSettings(context).theme)
        compose.onNodeWithText("Light").performClick()
        compose.waitForIdle()
        assertEquals(light, background)
        compose.onNodeWithContentDescription("Back to modules").performClick()
        compose.onNodeWithText("Choose a module").assertIsDisplayed()
    }

    @Test fun colorSchemeChangesTheAppAndIsRemembered() {
        assertEquals(listOf("Green", "Blue", "Purple"), ColorChoice.entries.map { it.label })
        var primary = Color.Unspecified
        val settings = AppSettings(context)
        compose.setContent {
            ItalianCardsTheme(settings.theme.isDark(), settings.colors) {
                primary = MaterialTheme.colorScheme.primary
                ItalianCardsApp(course, remember { Speaker(context) }, settings, remember { Progress(context) })
            }
        }
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Green").assertIsSelected()
        ColorChoice.entries.reversed().forEach { choice ->
            compose.onNodeWithText(choice.label).performScrollTo().performClick()
            compose.onNodeWithText(choice.label).assertIsSelected()
            captureScreenRoboImage("build/screens/settings-${choice.label}.png")
            assertEquals(choice.light.primary, primary)
            assertEquals(choice, AppSettings(context).colors)
        }
    }

    /** Opens the app as if it had just been restarted: nothing carries over but what was saved. */
    @Test fun continuePicksUpAfterARestart() {
        var launch by mutableStateOf(1)
        compose.setContent {
            key(launch) {
                val settings = remember { AppSettings(context) }
                ItalianCardsTheme(settings.theme.isDark(), settings.colors) {
                    ItalianCardsApp(course, remember { Speaker(context) }, settings, remember { Progress(context) })
                }
            }
        }
        fun restart() { launch++; compose.waitForIdle() }

        compose.onNodeWithContentDescription("Last seen").assertIsNotEnabled()
        compose.onNodeWithText("Modals and the past").performClick()
        swipeOn(); card(2)
        val first = course.flatMap { it.topics }.first { it.id == Progress(context).last?.topicId }
        restart()
        shot("continue-1")
        compose.onNodeWithContentDescription("Last seen").performClick()
        card(2)
        compose.onRoot().performTouchInput { swipeRight(width * 0.2f, width * 0.8f) }; compose.waitForIdle()
        card(1)
        compose.onNodeWithText(first.title).assertIsDisplayed()

        // Last viewed always reopens the same topic, even after its last example.
        swipeOn(); swipeOn(); swipeOn(); card(4)
        restart()
        compose.onNodeWithContentDescription("Last seen").performClick()
        card(4)
        assertEquals(first.id, Progress(context).last?.topicId)
    }

    @Test @Config(qualifiers = SMALL) fun everyModuleCanBeReachedOnASmallPhone() {
        Progress(context).moveTo("m5-1", 1)
        startApp()
        shot("small-home")
        compose.onNodeWithContentDescription("Surprise me").assertIsDisplayed()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("The future"))
        shot("small-home-scrolled")
        compose.onNodeWithText("The future").performClick()
        card(1)
        assertTrue(Progress(context).last!!.topicId.startsWith("m7-"))
    }

    @Test fun moduleCountsGrowAndNeverStartAgain() {
        val module = course[4]
        val size = module.topics.size
        val progress = Progress(context)
        assertEquals(0, progress.openedIn(module))
        startApp()
        compose.onAllNodesWithText("0 of $size").onFirst().assertExists()
        compose.onNodeWithText("Modals and the past").performClick()
        compose.onNodeWithContentDescription("Back to modules").performClick()
        compose.onNodeWithText("1 of $size").assertIsDisplayed()
        // A whole round, then the first topic of the next one.
        module.topics.forEach { progress.openTopic(it.id, progress.seen + it.id) }
        progress.openTopic(module.topics.first().id, setOf(module.topics.first().id))
        assertEquals(size, Progress(context).openedIn(module))
        assertEquals(0, Progress(context).openedIn(course[0]))
    }

    /** Version 0.2.24 saved only the current round, which becomes the starting count. */
    @Test fun countsStartFromWhatWasAlreadySeen() {
        context.getSharedPreferences("progress", Context.MODE_PRIVATE).edit()
            .putStringSet("seen", setOf("m1-1", "m1-2", "m7-3")).apply()
        assertEquals(2, Progress(context).openedIn(course[0]))
        assertEquals(1, Progress(context).openedIn(course.first { it.title == "The imperfect" }))
    }

    private fun someProgress() = Progress(context).run {
        course.forEachIndexed { i, m -> m.topics.take(if (i == 0) m.topics.size else maxOf(14 - 2 * i, 1)).forEach { openTopic(it.id, seen + it.id) } }
        moveTo("m6-2", 1)
    }

    @Test @Config(qualifiers = SMALL) fun countsFitOnASmallPhone() {
        someProgress()
        startApp()
        shot("counts-small")
    }

    @Test @Config(qualifiers = "w390dp-h844dp-night-420dpi") fun countsInDark() {
        someProgress()
        startApp()
        shot("counts-dark")
    }

    private fun openReset() {
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Reset progress").performScrollTo()
        compose.waitForIdle()
    }

    @Test fun resettingOneModuleLeavesTheOthers() {
        someProgress() // Last seen points into Prepositions (module 6).
        val prepositions = course[5]
        val before = course.map(Progress(context)::openedIn)
        startApp()
        openReset()
        shot("reset-1-settings")
        compose.onNodeWithText("Reset progress").performClick()
        compose.onNodeWithText("Reset").assertIsNotEnabled()
        compose.onNodeWithText("Prepositions").performClick()
        captureScreenRoboImage("build/screens/reset-2-dialog.png")
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(4, Progress(context).openedIn(course[5]))

        compose.onNodeWithText("Reset progress").performClick()
        compose.onNodeWithText("Reset").assertIsNotEnabled()
        compose.onNodeWithText("Prepositions").performClick()
        compose.onNodeWithText("Reset").performClick()
        compose.onNodeWithContentDescription("Back to modules").performClick()
        compose.onNodeWithText("0 of ${prepositions.topics.size}").assertIsDisplayed()
        compose.onNodeWithText("${course[0].topics.size} of ${course[0].topics.size}").assertIsDisplayed()
        compose.onNodeWithContentDescription("Last seen").assertIsNotEnabled()
        val saved = Progress(context)
        assertEquals(null, saved.last)
        assertEquals(before.mapIndexed { i, n -> if (i == 5) 0 else n }, course.map(saved::openedIn))
        assertTrue(saved.seen.none { id -> prepositions.topics.any { it.id == id } })
    }

    @Test fun resettingAnotherModuleKeepsContinue() {
        someProgress()
        Progress(context).reset(listOf(course[0]))
        assertEquals(LastVisit("m6-2", 1), Progress(context).last)
        assertEquals(0, Progress(context).openedIn(course[0]))
    }

    @Test fun englishIsHiddenUntilTurnedOn() {
        val settings = AppSettings(context)
        assertEquals(false, settings.showEnglish)
        startApp()
        compose.onNodeWithText("Modals and the past").performClick()
        swipeOn()
        compose.onNodeWithText("Example 1 of 3").assertExists()
        val englishShown = { course[4].topics.flatMap { t -> t.examples }.any { e ->
            compose.onAllNodesWithText(e.english).fetchSemanticsNodes().isNotEmpty() } }
        assertTrue(!englishShown())
        compose.onNodeWithContentDescription("Back to modules").performClick()
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Show").performScrollTo().performClick()
        compose.onNodeWithText("Show").assertIsSelected()
        assertEquals(true, AppSettings(context).showEnglish)
        compose.onNodeWithContentDescription("Back to modules").performClick()
        compose.onNodeWithContentDescription("Last seen").performClick()
        assertTrue(englishShown())
    }

    @Test fun tableListenButton() {
        ShadowTextToSpeech.addLanguageAvailability(Locale.ITALY)
        val speaker = Speaker(context)
        val engine = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
        if (speaker.state != SpeechState.Ready) engine.onInitListener.onInit(TextToSpeech.SUCCESS)
        val module = course[1]
        val topic = module.topics.first { it.title == "Fare and dare" }
        var said = ""
        compose.setContent { ItalianCardsTheme { CardsScreen(module, topic, { said = it }, {}, {}, {}) } }
        shot("table-listen-green")
        compose.onNodeWithContentDescription("Listen to the table").performClick()
        assertTrue(said, said.startsWith("fare. io faccio"))
    }

    @Test @Config(qualifiers = "w390dp-h844dp-night-420dpi") fun tableListenButtonDark() {
        val module = course[4]
        val topic = module.topics.first { it.title == "Reflexive verbs" }
        compose.setContent { ItalianCardsTheme(colors = ColorChoice.Blue) { CardsScreen(module, topic, {}, {}, {}, {}) } }
        shot("table-listen-blue-dark")
    }

    @Test @Config(qualifiers = SMALL) fun tableListenButtonSmall() {
        val module = course.first { m -> m.topics.any { it.title == "Merging da, in and su" } }
        val topic = module.topics.first { it.title == "Merging da, in and su" }
        compose.setContent { ItalianCardsTheme(colors = ColorChoice.Purple) { CardsScreen(module, topic, {}, {}, {}, {}) } }
        shot("table-listen-purple-small")
    }

    @Test fun situationsPreview() {
        startApp()
        shot("sit-1-home")
        compose.onNodeWithText("Situations").performClick()
        shot("sit-2-home-situations")
        // Surprise me follows the switch, and the switch stays put after closing the cards.
        repeat(5) {
            compose.onNodeWithContentDescription("Surprise me").performClick()
            compose.onNodeWithText(", scene ", substring = true).assertExists()
            compose.onNodeWithContentDescription("Back to modules").performClick()
        }
        compose.onNodeWithText("Reading the menu").assertIsDisplayed()
    }

    @Test fun situationsPreviewCards() {
        val module = course.first { it.isSituation }
        compose.setContent { ItalianCardsTheme { CardsScreen(module, module.topics.first(), {}, {}, {}, {}) } }
        shot("sit-3-scene")
        swipeOn(); swipeOn()
        shot("sit-4-dialogue")
    }

    @Test fun situationsPreviewEnglish() {
        val module = course.first { it.isSituation }
        val topic = module.topics.first()
        compose.setContent {
            ItalianCardsTheme(colors = ColorChoice.Blue) {
                CompositionLocalProvider(LocalShowEnglish provides true) { CardsScreen(module, topic, {}, {}, {}, {}) }
            }
        }
        swipeOn(); swipeOn()
        shot("sit-5-dialogue-english")
    }

    @Test fun tableColumnsLineUpUnderListen() {
        val module = course[2]
        val topic = module.topics.first { it.id == "m3-11" }
        compose.setContent { ItalianCardsTheme { CardsScreen(module, topic, {}, {}, {}, {}) } }
        val first = compose.onNodeWithText("mia madre").fetchSemanticsNode().boundsInRoot.left
        val second = compose.onNodeWithText("i miei fratelli").fetchSemanticsNode().boundsInRoot.left
        assertEquals(first, second, 0.5f)
        shot("align-m3-11")
    }

    @Test fun tappingTheNumberListsLessons() {
        startApp()
        compose.onNodeWithContentDescription("Show lessons in Description").performClick()
        shot("lessons-1-open")
        compose.onNodeWithText("Possessives with family").performScrollTo().performClick()
        compose.onNodeWithText("Module 3, topic 11").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back to modules").performClick()
        // The list stays open on the way back, with a tick by the lesson just read.
        compose.onNodeWithContentDescription("Hide lessons in Description").assertExists()
        compose.onAllNodes(isToggleable() and isOn()).assertCountEquals(1)
        shot("lessons-2-back")
        compose.onNodeWithContentDescription("Hide lessons in Description").performClick()
        compose.onNodeWithContentDescription("Show lessons in Description").assertExists()
        compose.onAllNodes(isToggleable()).assertCountEquals(0)
    }

    @Test fun situationScenesAreListed() {
        startApp()
        compose.onNodeWithText("Situations").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Show lessons in Hotel"))
        compose.onNodeWithContentDescription("Show lessons in Hotel").performClick()
        compose.onNodeWithText("Arriving early").assertIsDisplayed()
        shot("lessons-3-hotel")
    }

    @Test fun voiceSettingsLinkOpensTextToSpeech() {
        startApp()
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Text-to-speech settings").performScrollTo()
        captureScreenRoboImage("build/screens/voice-settings.png")
        compose.onNodeWithText("Text-to-speech settings").performClick()
        val started = shadowOf(context as android.app.Application).nextStartedActivity
        assertEquals(TTS_SETTINGS, started.action)
    }

    @Test fun greetingsKeepsWordsWhole() {
        showTopic("m4-7")
        // Each cell's text fits on lines that break only at spaces.
        compose.onNodeWithText("buongiorno, buonasera").assertExists()
        shot("words-m4-7")
    }

    @Test @Config(qualifiers = SMALL) fun greetingsKeepsWordsWholeOnASmallPhone() {
        showTopic("m4-7")
        shot("words-m4-7-small")
    }

    @Test fun backTwiceToLeave() {
        lateinit var back: androidx.activity.OnBackPressedDispatcher
        compose.setContent {
            back = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            val settings = remember { AppSettings(context) }
            ItalianCardsTheme(settings.theme.isDark(), settings.colors) {
                ItalianCardsApp(course, remember { Speaker(context) }, settings, remember { Progress(context) })
            }
        }
        // The first press is caught and shows the reminder.
        assertTrue(back.hasEnabledCallbacks())
        compose.runOnUiThread { back.onBackPressed() }
        compose.waitUntil(3000) { compose.onAllNodesWithText(LEAVE_HINT).fetchSemanticsNodes().isNotEmpty() }
        shot("back-once")
        // A few seconds later the reminder has gone and back is caught again.
        compose.waitUntil(5000) { compose.onAllNodesWithText(LEAVE_HINT).fetchSemanticsNodes().isEmpty() }
        compose.waitUntil(1000) { back.hasEnabledCallbacks() }
    }

    @Test fun checkingTopicsByHandAndSomethingNew() {
        startApp()
        shot("choices-1-fresh")
        val firstTopic = course[0].topics[0]
        compose.onNodeWithContentDescription("Show lessons in Foundations").performClick()
        // No tick to start with; tapping the space at the end of the row ticks the topic.
        compose.onNodeWithContentDescription("Done: ${firstTopic.title}").assertIsOff()
        compose.onNodeWithContentDescription("Done: ${firstTopic.title}").performClick()
        compose.onNodeWithContentDescription("Done: ${firstTopic.title}").assertIsOn()
        compose.onNodeWithText("1 of ${course[0].topics.size}").assertIsDisplayed()
        shot("choices-2-ticked")
        // Something new skips to the first unticked topic: topic 2.
        compose.onNodeWithContentDescription("Something new").performClick()
        compose.onNodeWithText("Module 1, topic 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back to modules").performClick()
        // Unticking topic 1 makes it the next new one again.
        compose.onNodeWithContentDescription("Done: ${firstTopic.title}").performClick()
        assertTrue(firstTopic.id !in Progress(context).opened)
        compose.onNodeWithContentDescription("Something new").performClick()
        compose.onNodeWithText("Module 1, topic 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back to modules").performClick()
        // Last seen goes back to topic 1, which was opened last.
        compose.onNodeWithContentDescription("Last seen").performClick()
        compose.onNodeWithText("Module 1, topic 1").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-xhdpi") fun tabletPortrait() {
        someProgress()
        startApp()
        shot("tablet-1-home")
        compose.onNodeWithText("Description").performClick()
        shot("tablet-2-card")
        swipeOn()
        shot("tablet-3-example")
    }

    @Test @Config(qualifiers = "w1280dp-h800dp-land-xhdpi") fun tabletLandscape() {
        startApp()
        shot("tablet-4-home-land")
        compose.onNodeWithText("Description").performClick()
        shot("tablet-5-card-land")
        compose.onNodeWithContentDescription("Back to modules").performClick()
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Same as device").assertExists()
        shot("tablet-6-settings-land")
    }

    @Test @Config(qualifiers = "w1280dp-h800dp-land-xhdpi") fun tabletContentIsCentered() {
        startApp()
        val row = compose.onNodeWithText("Foundations").fetchSemanticsNode().boundsInRoot
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        // The front page sits in a centered column no wider than MAX_CONTENT_WIDTH.
        with(compose.density) { assertTrue(row.left > (screen.width - MAX_CONTENT_WIDTH.toPx()) / 2 - 1) }
    }

    @Test fun dialoguesLineUpAfterTheDash() {
        val module = course.first { it.title == "Shops & markets" }
        val topic = module.topics.first { it.title == "At the checkout" }
        compose.setContent {
            ItalianCardsTheme {
                CompositionLocalProvider(LocalShowEnglish provides true) {
                    CardsScreen(module, topic, {}, {}, {}, {}, startCard = 3)
                }
            }
        }
        shot("dialogue-indent")
    }

    @Test @Config(qualifiers = SMALL) fun dialoguesOnASmallPhone() {
        val module = course.first { it.title == "Shops & markets" }
        val topic = module.topics.first { it.title == "At the checkout" }
        compose.setContent { ItalianCardsTheme { CardsScreen(module, topic, {}, {}, {}, {}, startCard = 3) } }
        shot("dialogue-indent-small")
    }

    @Test fun aSavedTopicThatNoLongerExistsIsIgnored() {
        assertEquals(null, findResume(course, LastVisit("gone", 2)))
        assertEquals(null, findResume(course, null))
        assertEquals(3, findResume(course, LastVisit("m1-1", 99))?.card)
    }

    @Test fun settingsListsTheVoices() {
        ShadowTextToSpeech.addLanguageAvailability(Locale.ITALY)
        listOf("it-a", "it-b").forEach {
            ShadowTextToSpeech.addVoice(Voice(it, Locale.ITALY, Voice.QUALITY_HIGH, Voice.LATENCY_LOW, it == "it-b", emptySet()))
        }
        val speaker = Speaker(context)
        val engine = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
        if (speaker.state != SpeechState.Ready) engine.onInitListener.onInit(TextToSpeech.SUCCESS)
        val settings = AppSettings(context)
        compose.setContent {
            ItalianCardsTheme(colors = settings.colors) { SettingsScreen(course, settings, speaker, remember { Progress(context) }) {} }
        }
        compose.onNodeWithText("Voice 2").performScrollTo().performClick()
        compose.onNodeWithText("Voice 2").assertIsSelected()
        assertEquals("it-b", speaker.chosenVoice)
        assertTrue(engine.lastSpokenText.startsWith("Ciao"))
        shot("settings-voices")
    }

    /** Text needs a contrast of at least 4.5 to 1 in every scheme. */
    @Test fun everyColorSchemeIsReadable() {
        ColorChoice.entries.forEach { choice ->
            listOf(choice.light, choice.dark).forEach { c ->
                listOf(
                    c.onBackground to c.background,
                    c.onSecondaryContainer to c.secondaryContainer,
                    c.onSurfaceVariant to c.secondaryContainer,
                    c.onSurfaceVariant to c.surfaceContainerLowest,
                    c.onPrimary to c.primary,
                    c.primary to c.surfaceContainerLowest,
                    c.onPrimaryContainer to c.primaryContainer,
                    c.tertiary to c.primaryContainer,
                    c.onTertiaryContainer to c.tertiaryContainer,
                ).forEach { (text, behind) ->
                    val (dim, bright) = listOf(text.luminance(), behind.luminance()).sorted()
                    val contrast = (bright + 0.05f) / (dim + 0.05f)
                    assertTrue("${choice.label}: $text on $behind is $contrast", contrast >= 4.5f)
                }
            }
        }
    }

    @Test fun theActivityStarts() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup()
        activity.pause().stop().destroy()
    }

    @Test fun menuOpensAbout() {
        startApp()
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screens/menu.png")
        compose.onNodeWithText("About").performClick()
        compose.onNodeWithText(BuildConfig.VERSION_NAME, substring = true).assertIsDisplayed()
        compose.onNodeWithText(BuildConfig.BUILD_DATE, substring = true).assertIsDisplayed()
        assertTrue(BuildConfig.VERSION_NAME, Regex("""\d+\.\d+\.\d+""").matches(BuildConfig.VERSION_NAME))
        assertEquals(BuildConfig.BUILD_DATE, java.time.LocalDate.parse(BuildConfig.BUILD_DATE).toString())
        captureScreenRoboImage("build/screens/about.png")
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Choose a module").assertIsDisplayed()
    }

    @Test fun listenAsksForAVoiceOnceThenSpeaks() {
        ShadowTextToSpeech.addLanguageAvailability(Locale.ITALY)
        listOf("it-a", "it-b").forEach {
            ShadowTextToSpeech.addVoice(Voice(it, Locale.ITALY, Voice.QUALITY_HIGH, Voice.LATENCY_LOW, it == "it-b", emptySet()))
        }
        val speaker = Speaker(context)
        val engine = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())
        if (speaker.state != SpeechState.Ready) engine.onInitListener.onInit(TextToSpeech.SUCCESS)
        assertEquals(SpeechState.Ready, speaker.state)
        compose.setContent { ItalianCardsTheme { ItalianCardsApp(course, speaker, AppSettings(context), remember { Progress(context) }) } }
        compose.onNodeWithText("Core verbs").performClick()
        swipeOn()
        compose.onAllNodesWithText("Listen")[0].performClick()
        compose.onNodeWithText("Voice 2").performClick()
        compose.onNodeWithText("Voice 2").assertIsSelected()
        compose.onNodeWithText("Voice 1").assertIsNotSelected()
        captureScreenRoboImage("build/screens/voices.png")
        assertEquals("it-b", speaker.chosenVoice)
        compose.onNodeWithText("Done").performClick()
        compose.onAllNodesWithText("Listen")[0].performClick()
        val spoken = engine.lastSpokenText
        assertTrue(spoken, course[1].topics.any { t -> t.examples.first().spoken == spoken })
        // The choice is remembered the next time the app opens.
        assertEquals("it-b", Speaker(context).chosenVoice)
    }

    @Test @Config(qualifiers = "w390dp-h844dp-night-420dpi") fun darkTheme() {
        showTopic("m5-11")
        shot("dark-explanation")
        swipeOn()
        shot("dark-example")
    }

    @Test @Config(qualifiers = SMALL) fun smallPhoneLastCard() {
        showTopic("m3-12")
        swipeOn(); swipeOn(); swipeOn()
        compose.onNodeWithContentDescription("Next topic").assertExists()
        shot("small-last-example")
    }

    private fun showTopic(id: String) {
        val module = course.first { m -> m.topics.any { it.id == id } }
        val topic = module.topics.first { it.id == id }
        compose.setContent {
            ItalianCardsTheme { Surface { CardsScreen(module, topic, {}, {}, {}, {}) } }
        }
    }
}

/** Draws every explanation card, so a table that wraps badly is easy to spot. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = PHONE)
class EveryTopicTest(private val module: Int) {
    @get:Rule val compose = createComposeRule()

    @Test fun drawExplanations() {
        val m = loadCourse(RuntimeEnvironment.getApplication())[module]
        val current = androidx.compose.runtime.mutableStateOf(m.topics.first())
        compose.setContent {
            ItalianCardsTheme { CardsScreen(m, current.value, {}, {}, {}, {}) }
        }
        m.topics.forEach { t ->
            compose.runOnIdle { current.value = t }
            compose.onNodeWithText(t.title).assertExists()
            compose.onNode(isRoot()).captureRoboImage("build/screens/topics/${t.id}.png")
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "module {0}")
        fun modules() = (0..22).map { arrayOf<Any>(it) }
    }
}
