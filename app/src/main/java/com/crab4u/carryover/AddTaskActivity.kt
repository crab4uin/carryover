package com.crab4u.carryover

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.Toast
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** A small dialog to add a task: a one-off, every day, or on chosen weekdays. */
class AddTaskActivity : Activity() {

    private lateinit var input: EditText
    private lateinit var kind: RadioGroup
    private lateinit var dayBoxes: List<CheckBox>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add)

        input = findViewById(R.id.input)
        kind = findViewById(R.id.kind)
        val days = findViewById<LinearLayout>(R.id.days)

        dayBoxes = DayOfWeek.values().map { day ->
            CheckBox(this).apply {
                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }.also { days.addView(it) }
        }
        kind.setOnCheckedChangeListener { _, checked ->
            days.visibility = if (checked == R.id.kind_days) android.view.View.VISIBLE else android.view.View.GONE
        }

        // Text shared from another app arrives here.
        if (intent?.action == Intent.ACTION_SEND) {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let { input.setText(it.take(TaskStore.MAX_LENGTH)) }
        }

        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) { save(); true } else false
        }
        findViewById<Button>(R.id.cancel).setOnClickListener { finish() }
        findViewById<Button>(R.id.save).setOnClickListener { save() }
    }

    private fun save() {
        val text = input.text.toString()
        if (text.isBlank()) {
            input.error = getString(R.string.error_empty)
            return
        }
        val mask = when (kind.checkedRadioButtonId) {
            R.id.kind_daily -> TaskStore.EVERY_DAY
            R.id.kind_days -> dayBoxes.foldIndexed(0) { i, acc, box -> if (box.isChecked) acc or (1 shl i) else acc }
            else -> 0
        }
        if (kind.checkedRadioButtonId == R.id.kind_days && mask == 0) {
            Toast.makeText(this, R.string.error_no_days, Toast.LENGTH_SHORT).show()
            return
        }
        if (!TaskStore.add(this, text, mask)) {
            Toast.makeText(this, R.string.error_full, Toast.LENGTH_SHORT).show()
            return
        }
        TodoWidgetProvider.refreshAll(this)
        setResult(RESULT_OK)
        finish()
    }
}
