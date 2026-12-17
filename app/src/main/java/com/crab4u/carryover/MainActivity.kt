package com.crab4u.carryover

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView

/** The app screen: today's list, tick by tap, delete by long press, and a button to place the widget. */
class MainActivity : Activity() {

    private lateinit var list: ListView
    private lateinit var count: TextView
    private val adapter = TaskAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        list = findViewById(R.id.list)
        count = findViewById(R.id.count)
        list.adapter = adapter
        list.emptyView = findViewById(R.id.empty)

        list.setOnItemClickListener { _, _, position, _ ->
            TaskStore.toggle(this, adapter.getItem(position).id)
            changed()
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            val task = adapter.getItem(position)
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(task.text)
                .setPositiveButton(R.string.delete) { _, _ -> TaskStore.delete(this, task.id); changed() }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            true
        }
        findViewById<Button>(R.id.add).setOnClickListener {
            startActivity(Intent(this, AddTaskActivity::class.java))
        }

        val pin = findViewById<Button>(R.id.pin)
        val manager = getSystemService(AppWidgetManager::class.java)
        if (manager != null && manager.isRequestPinAppWidgetSupported) {
            pin.setOnClickListener {
                manager.requestPinAppWidget(ComponentName(this, TodoWidgetProvider::class.java), null, null)
            }
        } else {
            pin.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun changed() {
        refresh()
        TodoWidgetProvider.refreshAll(this)
    }

    private fun refresh() {
        val today = TaskStore.today()
        adapter.today = today
        adapter.rows = TaskStore.forToday(this, today)
        adapter.notifyDataSetChanged()
        val left = adapter.rows.count { !it.isDone(today) }
        count.text = when {
            adapter.rows.isEmpty() -> getString(R.string.count_empty)
            left == 0 -> getString(R.string.count_all_done)
            else -> resources.getQuantityString(R.plurals.count_left, left, left)
        }
    }

    private inner class TaskAdapter : BaseAdapter() {
        var rows: List<Task> = emptyList()
        var today = TaskStore.today()

        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = rows[position].id

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.app_row, parent, false)
            val task = rows[position]
            val done = task.isDone(today)
            view.findViewById<ImageView>(R.id.tick).setImageResource(if (done) R.drawable.ic_tick_on else R.drawable.ic_tick_off)
            view.findViewById<TextView>(R.id.text).apply {
                text = task.text
                setTextColor(getColor(if (done) R.color.ink_soft else R.color.ink))
            }
            view.findViewById<TextView>(R.id.note).apply {
                val note = when {
                    done -> null
                    task.repeats -> getString(R.string.repeats)
                    task.isOverdue(today) -> getString(R.string.overdue)
                    else -> null
                }
                text = note ?: ""
                visibility = if (note == null) View.GONE else View.VISIBLE
            }
            view.contentDescription = getString(if (done) R.string.state_done else R.string.state_todo) + ", " + task.text
            return view
        }
    }
}
