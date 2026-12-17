package com.notes.lite.ui

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import com.notes.lite.pen.ButtonAction
import com.notes.lite.pen.PenSettings

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = PenSettings(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        root.addView(TextView(this).apply { text = "Pen buttons"; textSize = 20f })
        root.addView(actionRow("Pen button A (sends Page Down)", settings.primary) { settings.primary = it })
        root.addView(actionRow("Pen button B (sends Page Up)", settings.secondary) { settings.secondary = it })
        root.addView(Switch(this).apply {
            text = "Dark theme"
            isChecked = settings.theme == AppTheme.DARK
            setOnCheckedChangeListener { _, checked ->
                settings.theme = if (checked) AppTheme.DARK else AppTheme.PAPER
            }
        })
        root.addView(Switch(this).apply {
            text = "Finger input (scroll and zoom)"
            isChecked = settings.fingersEnabled
            setOnCheckedChangeListener { _, checked -> settings.fingersEnabled = checked }
        })
        root.addView(TextView(this).apply {
            text = "The Xiaomi Focus Pen reports its buttons as Page Down and Page Up key presses. " +
                "Press a pen button to see which action it triggers, and swap them here if needed. " +
                "Page Up / Page Down keys on a keyboard trigger the same actions."
        })
        setContentView(ScrollView(this).apply {
            addView(root)
            padForSystemBars()
        })
    }

    private fun label(a: ButtonAction) = when (a) {
        ButtonAction.ERASER -> "Eraser (press to switch on or off)"
        ButtonAction.UNDO -> "Undo"
        ButtonAction.REDO -> "Redo"
        ButtonAction.PEN -> "Pen"
        ButtonAction.NEXT_COLOR -> "Next favorite color"
    }

    private fun actionRow(title: String, current: ButtonAction, onPick: (ButtonAction) -> Unit): View {
        val actions = ButtonAction.values()
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 24, 0, 24)
            addView(TextView(context).apply { text = title })
            addView(Spinner(context).apply {
                adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, actions.map { label(it) })
                setSelection(actions.indexOf(current))
                onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        onPick(actions[position])
                    }

                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
            })
        }
    }
}
