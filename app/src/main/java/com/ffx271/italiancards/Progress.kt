package com.ffx271.italiancards

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The last card the user was on. Card 0 is the explanation. */
data class LastVisit(val topicId: String, val card: Int)

/** Where the user is in the course, remembered between launches. */
class Progress(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("progress", Context.MODE_PRIVATE)

    var last by mutableStateOf(prefs.getString(KEY_TOPIC, null)?.let { LastVisit(it, prefs.getInt(KEY_CARD, 0)) })
        private set

    /** Topics shown in the current round of each module, so none repeats too soon. */
    var seen: Set<String> = prefs.getStringSet(KEY_SEEN, null).orEmpty().toSet()
        private set

    /** Every topic ever opened, for the counts on the front page. Unlike [seen], it never starts again. */
    var opened by mutableStateOf(prefs.getStringSet(KEY_OPENED, null)?.toSet() ?: seen)
        private set

    fun openedIn(module: Module): Int = module.topics.count { it.id in opened }

    fun openTopic(topicId: String, seen: Set<String>) {
        this.seen = seen
        opened = opened + topicId
        last = LastVisit(topicId, 0)
        prefs.edit()
            .putStringSet(KEY_SEEN, seen)
            .putStringSet(KEY_OPENED, opened)
            .putString(KEY_TOPIC, topicId)
            .putInt(KEY_CARD, 0)
            .apply()
    }

    /** Ticks or unticks a topic by hand, from the lesson list. */
    fun setChecked(topicId: String, checked: Boolean) {
        opened = if (checked) opened + topicId else opened - topicId
        prefs.edit().putStringSet(KEY_OPENED, opened).apply()
    }

    fun moveTo(topicId: String, card: Int) {
        last = LastVisit(topicId, card)
        prefs.edit().putString(KEY_TOPIC, topicId).putInt(KEY_CARD, card).apply()
    }

    /** Starts these modules over. Continue goes too if it points into one of them. */
    fun reset(modules: List<Module>) {
        val ids = modules.flatMap { it.topics }.map { it.id }.toSet()
        seen = seen - ids
        opened = opened - ids
        if (last?.topicId in ids) last = null
        prefs.edit()
            .putStringSet(KEY_SEEN, seen)
            .putStringSet(KEY_OPENED, opened)
            .putString(KEY_TOPIC, last?.topicId)
            .putInt(KEY_CARD, last?.card ?: 0)
            .apply()
    }

    private companion object {
        const val KEY_TOPIC = "topic"
        const val KEY_CARD = "card"
        const val KEY_SEEN = "seen"
        const val KEY_OPENED = "opened"
    }
}

/** The last topic viewed, offered on the front page's Where next? card. */
data class Resume(val module: Module, val topic: Topic, val card: Int) {
    val detail: String get() = "${module.place}, card ${card + 1} of ${topic.examples.size + 1}"
}

/** The first topic without a tick, in list order, on one side of the front page. Null if all are ticked. */
fun firstUnchecked(course: List<Module>, situations: Boolean, opened: Set<String>): Pair<Module, Topic>? =
    course.filter { it.isSituation == situations }
        .firstNotNullOfOrNull { m -> m.topics.firstOrNull { it.id !in opened }?.let { m to it } }

/** Null before the first visit, or if the saved topic is no longer in the course. */
fun findResume(course: List<Module>, last: LastVisit?): Resume? {
    val module = course.find { m -> m.topics.any { it.id == last?.topicId } } ?: return null
    val topic = module.topics.first { it.id == last?.topicId }
    return Resume(module, topic, last!!.card.coerceIn(0, topic.examples.size))
}
