package com.crab4u.carryover

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/** Feeds the rows of the widget's list. */
class TodoListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(applicationContext)

    private class Factory(private val context: Context) : RemoteViewsFactory {
        private var rows: List<Task> = emptyList()
        private var today = TaskStore.today()

        override fun onCreate() = Unit
        override fun onDataSetChanged() {
            today = TaskStore.today()
            rows = TaskStore.forToday(context, today)
        }
        override fun onDestroy() = Unit
        override fun getCount() = rows.size
        override fun getViewTypeCount() = 1
        override fun getItemId(position: Int) = rows.getOrNull(position)?.id ?: position.toLong()
        override fun hasStableIds() = true
        override fun getLoadingView(): RemoteViews? = null

        override fun getViewAt(position: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_row)
            val task = rows.getOrNull(position) ?: return views
            val done = task.isDone(today)

            views.setTextViewText(R.id.text, task.text)
            views.setTextColor(R.id.text, context.getColor(if (done) R.color.ink_soft else R.color.ink))
            views.setImageViewResource(R.id.tick, if (done) R.drawable.ic_tick_on else R.drawable.ic_tick_off)

            val note = when {
                done -> null
                task.repeats -> context.getString(R.string.repeats)
                task.isOverdue(today) -> context.getString(R.string.overdue)
                else -> null
            }
            views.setTextViewText(R.id.note, note ?: "")
            views.setViewVisibility(R.id.note, if (note == null) android.view.View.GONE else android.view.View.VISIBLE)

            val state = context.getString(if (done) R.string.state_done else R.string.state_todo)
            views.setContentDescription(R.id.row, "$state, ${task.text}")
            views.setOnClickFillInIntent(R.id.row, Intent().putExtra(TodoWidgetProvider.EXTRA_ID, task.id))
            return views
        }
    }
}
