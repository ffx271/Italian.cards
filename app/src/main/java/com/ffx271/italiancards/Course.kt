package com.ffx271.italiancards

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** The course, read from assets/cards.json. Text wrapped in *asterisks* is emphasised. */
data class Module(val id: Int, val title: String, val summary: String, val topics: List<Topic>)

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
    /** The sentence without emphasis marks, for speech. */
    val spoken: String get() = italian.replace("*", "")
}

fun loadCourse(context: Context): List<Module> =
    parseCourse(context.assets.open("cards.json").bufferedReader().use { it.readText() })

fun parseCourse(json: String): List<Module> =
    JSONObject(json).getJSONArray("modules").objects().map { m ->
        Module(
            id = m.getInt("id"),
            title = m.getString("title"),
            summary = m.getString("summary"),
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
