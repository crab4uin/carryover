package com.crab4u.carryover

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * One task. [repeatDays] is a bit mask of weekdays (Monday = bit 0 … Sunday = bit 6); 0 means a one-off task.
 * A one-off task stays until it is ticked; once ticked it is cleared the next day.
 * A repeating task shows on its days and its tick resets each day.
 */
data class Task(
    val id: Long,
    val text: String,
    val addedDay: Long,
    val doneDay: Long?,
    val repeatDays: Int,
) {
    val repeats get() = repeatDays != 0
    fun isDone(today: Long) = doneDay == today
    fun isDueOn(day: Long): Boolean {
        if (!repeats) return true
        val bit = LocalDate.ofEpochDay(day).dayOfWeek.value - 1
        return repeatDays and (1 shl bit) != 0
    }
    fun isOverdue(today: Long) = !repeats && addedDay < today && !isDone(today)
}

object TaskStore {
    private const val PREFS = "carryover"
    private const val KEY_TASKS = "tasks"
    private const val KEY_NEXT = "next_id"
    const val MAX_TASKS = 200
    const val MAX_LENGTH = 200
    const val EVERY_DAY = 0b1111111

    fun today(): Long = LocalDate.now().toEpochDay()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** All tasks, with yesterday's ticked one-offs cleared away. */
    @Synchronized
    fun all(context: Context, today: Long = today()): List<Task> {
        val raw = read(context)
        val kept = raw.filter { it.repeats || it.doneDay == null || it.doneDay >= today }
        if (kept.size != raw.size) write(context, kept)
        return kept
    }

    /** What the widget shows today: due repeating tasks first, then one-offs, overdue ones at the top of those. */
    fun forToday(context: Context, today: Long = today()): List<Task> {
        val list = all(context, today).filter { it.isDueOn(today) }
        return list.sortedWith(compareBy<Task>({ !it.repeats }, { !it.isOverdue(today) }, { it.addedDay }, { it.id }))
    }

    @Synchronized
    fun toggle(context: Context, id: Long, today: Long = today()) {
        val list = all(context, today).map {
            if (it.id == id) it.copy(doneDay = if (it.isDone(today)) null else today) else it
        }
        write(context, list)
    }

    /** Returns false when the list is full or the text is empty. */
    @Synchronized
    fun add(context: Context, text: String, repeatDays: Int, today: Long = today()): Boolean {
        val clean = text.trim().replace(Regex("\\s+"), " ").take(MAX_LENGTH)
        val list = all(context, today)
        if (clean.isEmpty() || list.size >= MAX_TASKS) return false
        val p = prefs(context)
        val id = p.getLong(KEY_NEXT, 1L)
        p.edit().putLong(KEY_NEXT, id + 1).apply()
        write(context, list + Task(id, clean, today, null, repeatDays))
        return true
    }

    @Synchronized
    fun delete(context: Context, id: Long) {
        write(context, read(context).filter { it.id != id })
    }

    private fun read(context: Context): List<Task> {
        val json = prefs(context).getString(KEY_TASKS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Task(
                    id = o.getLong("id"),
                    text = o.getString("text"),
                    addedDay = o.getLong("added"),
                    doneDay = if (o.has("done") && !o.isNull("done")) o.getLong("done") else null,
                    repeatDays = o.optInt("repeat", 0),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun write(context: Context, list: List<Task>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("text", t.text)
                put("added", t.addedDay)
                put("done", t.doneDay ?: JSONObject.NULL)
                put("repeat", t.repeatDays)
            })
        }
        prefs(context).edit().putString(KEY_TASKS, arr.toString()).apply()
    }
}
