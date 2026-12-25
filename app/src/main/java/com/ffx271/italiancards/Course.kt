package com.ffx271.italiancards

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** The course, read from assets/cards.json. Text wrapped in *asterisks* is emphasised. */
data class Module(
    val id: Int,
    val title: String,
    val summary: String,
    val topics: List<Topic>,
    /** Grammar modules follow the course. Situations teach the words for a real-world setting. */
    val isSituation: Boolean = false,
    /** For a situation, the name of its icon: cafe, shop or transport. */
    val icon: String? = null,
) {
    /** How the module is named on cards: "Module 3", or a situation's own title. */
    val place: String get() = if (isSituation) title else "Module $id"
}

data class Topic(
    val id: String,
    /** 0 for a supplementary lesson without a number. */
    val lesson: Int,
    val title: String,
    val body: String,
    val rows: List<List<String>>,
    val note: String,
    val examples: List<Example>,
)

data class Example(val italian: String, val english: String, val why: String) {
    /** The sentence without emphasis marks or dialogue dashes, for speech. */
    val spoken: String get() = italian.replace("*", "").replace("— ", "").replace("\n", " ")
}

fun loadCourse(context: Context): List<Module> =
    parseCourse(context.assets.open("cards.json").bufferedReader().use { it.readText() })

fun parseCourse(json: String): List<Module> =
    JSONObject(json).getJSONArray("modules").objects().map { m ->
        Module(
            id = m.getInt("id"),
            title = m.getString("title"),
            summary = m.getString("summary"),
            isSituation = m.optString("section") == "situations",
            icon = m.optString("icon").ifEmpty { null },
            topics = m.getJSONArray("topics").objects().map { t ->
                Topic(
                    id = t.getString("id"),
                    lesson = t.getInt("lesson"),
                    title = t.getString("title"),
                    body = t.getString("body"),
                    rows = t.getJSONArray("rows").let { rows ->
                        List(rows.length()) { r ->
                            val row = rows.getJSONArray(r)
                            List(row.length()) { row.getString(it) }
                        }
                    },
                    note = t.getString("note"),
                    examples = t.getJSONArray("examples").objects().map { e ->
                        Example(e.getString("italian"), e.getString("english"), e.getString("why"))
                    },
                )
            },
        )
    }

private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

/**
 * Picks a random topic the user hasn't seen this round. Once every topic in the module
 * has been seen, starts a new round without repeating the current topic straight away.
 */
fun pickTopic(module: Module, seen: Set<String>, current: String? = null): Topic {
    val unseen = module.topics.filter { it.id !in seen && it.id != current }
    return unseen.ifEmpty { module.topics.filter { it.id != current } }
        .ifEmpty { module.topics }
        .random()
}

private val PRONOUNS = setOf("io", "tu", "lui, lei", "noi", "voi", "loro")

/**
 * What the Listen button on an explanation card says: the Italian in its table, or null if there is none.
 * A conjugation table is read verb by verb ("fare. io faccio, tu fai, …"), or row by row when it has no
 * verb names. Any other table reads only its *marked* words, which are the Italian ones.
 */
fun spokenTable(rows: List<List<String>>): String? {
    val header = rows.first().takeIf { it.first().isEmpty() }
    val body = if (header != null) rows.drop(1) else rows
    val spoken = if (body.all { it.first() in PRONOUNS }) {
        if (header != null) {
            (1 until header.size).map { c ->
                header[c].plain() + ". " + body.joinToString(", ") { "${it[0]} ${it[c].plain()}" }
            }
        } else {
            body.map { row -> row.joinToString(" ") { it.plain() } }
        }
    } else {
        body.map { row -> row.flatMap { it.marked() }.joinToString(", ") }
    }
    return spoken.filter { it.isNotBlank() }.joinToString(". ").ifBlank { null }
}

private fun String.marked(): List<String> =
    // A cell marked ✗ shows a mistake, so it is never read out.
    if ("✗" in this) emptyList() else split("*").filterIndexed { i, _ -> i % 2 == 1 }.map { it.plain() }.filter { it.isNotEmpty() && !it.startsWith("-") }

/** Turns written shorthand into something a voice can say: "andato/a" becomes "andato, andata". */
private fun String.plain(): String = replace("*", "")
    .replace(" → ", ", ")
    // Stress marks such as "ra-GAZ-zo" are read as the plain word.
    .let { if (Regex("""\p{L}+(-\p{L}+)+""").matches(it)) it.replace("-", "").lowercase() else it }
    .replace(Regex("""(\p{L}+)([aeio]), -([aeio])\b""")) { m -> "${m.groupValues[1]}${m.groupValues[2]}, ${m.groupValues[1]}${m.groupValues[3]}" }
    .replace(Regex("""(\p{L}+)([aeio])/([aeio])\b""")) { m -> "${m.groupValues[1]}${m.groupValues[2]}, ${m.groupValues[1]}${m.groupValues[3]}" }
    .trim()

/**
 * The topic after [topic] in list order: the next one in its module, or the first topic of the next
 * module on the same side of the front page (grammar or situations), going back to the first at the end.
 */
fun nextTopic(course: List<Module>, topic: Topic): Topic {
    val module = course.first { m -> topic in m.topics }
    val i = module.topics.indexOf(topic)
    if (i < module.topics.lastIndex) return module.topics[i + 1]
    val side = course.filter { it.isSituation == module.isSituation }
    return side[(side.indexOf(module) + 1) % side.size].topics.first()
}
