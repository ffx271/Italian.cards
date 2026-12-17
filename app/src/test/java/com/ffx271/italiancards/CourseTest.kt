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
}
