package com.crab4u.carryover

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId

class TodoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { draw(context, manager, it) }
        manager.notifyAppWidgetViewDataChanged(ids, R.id.list)
        scheduleMidnight(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE -> {
                val id = intent.getLongExtra(EXTRA_ID, -1L)
                if (id >= 0) TaskStore.toggle(context, id)
                refreshAll(context)
            }
            ACTION_MIDNIGHT, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED -> {
                refreshAll(context)
                scheduleMidnight(context)
            }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(midnightIntent(context))
    }

    companion object {
        const val ACTION_TOGGLE = "com.crab4u.carryover.TOGGLE"
        const val ACTION_MIDNIGHT = "com.crab4u.carryover.MIDNIGHT"
        const val EXTRA_ID = "id"

        /** Redraws every placed widget. Call after any change to the tasks. */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodoWidgetProvider::class.java))
            if (ids.isEmpty()) return
            ids.forEach { draw(context, manager, it) }
            manager.notifyAppWidgetViewDataChanged(ids, R.id.list)
        }

        private fun draw(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val today = TaskStore.today()
            val tasks = TaskStore.forToday(context, today)
            val done = tasks.count { it.isDone(today) }
            val left = tasks.size - done
            val views = RemoteViews(context.packageName, R.layout.widget_todo)

            views.setTextViewText(
                R.id.count,
                when {
                    tasks.isEmpty() -> context.getString(R.string.count_empty)
                    left == 0 -> context.getString(R.string.count_all_done)
                    else -> context.resources.getQuantityString(R.plurals.count_left, left, left)
                },
            )
            views.setProgressBar(R.id.progress, maxOf(tasks.size, 1), done, false)

            // The list of tasks, drawn by TodoListService. The unique data URI keeps each widget's list separate.
            val adapter = Intent(context, TodoListService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            @Suppress("DEPRECATION")
            views.setRemoteAdapter(R.id.list, adapter)
            views.setEmptyView(R.id.list, R.id.empty)

            // Tapping a row sends a toggle broadcast; each row fills in its own task ID.
            val toggle = Intent(context, TodoWidgetProvider::class.java).setAction(ACTION_TOGGLE)
            val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            views.setPendingIntentTemplate(
                R.id.list,
                PendingIntent.getBroadcast(context, widgetId, toggle, PendingIntent.FLAG_UPDATE_CURRENT or mutable),
            )

            val add = Intent(context, AddTaskActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            views.setOnClickPendingIntent(
                R.id.add,
                PendingIntent.getActivity(context, 1, add, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            val open = Intent(context, MainActivity::class.java)
            views.setOnClickPendingIntent(
                R.id.header,
                PendingIntent.getActivity(context, 2, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )

            manager.updateAppWidget(widgetId, views)
        }

        private fun midnightIntent(context: Context): PendingIntent {
            val intent = Intent(context, TodoWidgetProvider::class.java).setAction(ACTION_MIDNIGHT)
            return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /** Asks for a wake-up just after the next midnight, so ticked tasks clear and open ones carry over. Needs no special permission. */
        fun scheduleMidnight(context: Context) {
            val next = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 5_000
            context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, next, midnightIntent(context))
        }
    }
}
