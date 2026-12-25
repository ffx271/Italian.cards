package com.ffx271.italiancards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CourseTest {
    private val course = loadCourse(RuntimeEnvironment.getApplication())
    private val topics = course.flatMap { it.topics }

    @Test fun everyCardIsComplete() {
        assertEquals(topics.size, topics.map { it.id }.toSet().size)
        topics.forEach { t ->
            assertTrue(t.id, t.examples.isNotEmpty() && t.rows.isNotEmpty())
            assertEquals(t.id, 1, t.rows.map { it.size }.toSet().size)
            (listOf(t.body, t.note) + t.rows.flatten() + t.examples.map { it.italian })
                .forEach { s -> assertEquals(s, 0, s.count { it == '*' } % 2) }
            t.examples.forEach { assertTrue(it.italian, '*' in it.italian && '*' !in it.spoken) }
        }
    }

    @Test fun aRoundShowsEveryTopicOnceThenStartsAgain() {
        val module = course.first()
        val seen = mutableSetOf<String>()
        repeat(module.topics.size) { assertTrue(seen.add(pickTopic(module, seen).id)) }
        val last = seen.last()
        repeat(50) { assertNotEquals(last, pickTopic(module, emptySet(), last).id) }
    }

    @Test fun tablesAreReadAloudSensibly() {
        val all = course.flatMap { m -> m.topics.map { t -> "${t.id} ${t.title}: ${spokenTable(t.rows)}" } }
        java.io.File("build/screens").mkdirs()
        java.io.File("build/screens/spoken.txt").writeText(all.joinToString("\n"))
        val dare = course.flatMap { it.topics }.first { it.title == "Fare and dare" }
        assertEquals(
            "fare. io faccio, tu fai, lui, lei fa, noi facciamo, voi fate, loro fanno. " +
                "dare. io do, tu dai, lui, lei dà, noi diamo, voi date, loro danno",
            spokenTable(dare.rows),
        )
        assertEquals("io mi alzo. tu ti alzi", spokenTable(listOf(listOf("io", "*mi*", "*alzo*"), listOf("tu", "*ti*", "*alzi*"))))
        assertEquals("io sono andato, andata", spokenTable(listOf(listOf("io", "*sono*", "*andato/a*"))))
        assertEquals(null, spokenTable(listOf(listOf("one", "two"))))
        assertEquals("Altro? No, grazie.", Example("— *Altro?*\n— No, grazie.", "", "").spoken)
        assertEquals("ragazzo, città", spokenTable(listOf(listOf("*ra-GAZ-zo*", "*cit-TÀ*"))))
        assertEquals("nostro, nostra", spokenTable(listOf(listOf("our", "*nostro, -a*"))))
        assertEquals("posso aiutarti", spokenTable(listOf(listOf("*posso aiutarti*"), listOf("*voglio lo vedere ✗*"))))
        all.forEach { assertTrue(it, '*' !in it && '/' !in it && '→' !in it) }
    }

    @Test fun everySituationHasAnIcon() {
        val known = setOf("cafe", "menu", "shop", "money", "transport", "directions", "hotel", "people", "plans", "pharmacy", "sos")
        course.filter { it.isSituation }.forEach { assertTrue(it.title, it.icon in known) }
        assertEquals(11, course.count { it.isSituation })
    }

    @Test fun nextTopicGoesInListOrder() {
        val grammar = course.filter { !it.isSituation }
        val situations = course.filter { it.isSituation }
        val m3 = grammar[2]
        assertEquals(m3.topics[1], nextTopic(course, m3.topics[0]))
        assertEquals(grammar[3].topics.first(), nextTopic(course, m3.topics.last()))
        assertEquals(grammar.first().topics.first(), nextTopic(course, grammar.last().topics.last()))
        assertEquals(situations[1].topics.first(), nextTopic(course, situations[0].topics.last()))
        assertEquals(situations.first().topics.first(), nextTopic(course, situations.last().topics.last()))
    }

    /** Tables and examples only ever show correct Italian. Mistakes are described in the English text. */
    @Test fun noWrongItalianOnTheCards() {
        course.flatMap { it.topics }.forEach { t ->
            t.rows.flatten().forEach { assertTrue("${t.id}: $it", '✗' !in it) }
            t.examples.forEach { assertTrue("${t.id}: ${it.italian}", '✗' !in it.italian) }
        }
    }
}
