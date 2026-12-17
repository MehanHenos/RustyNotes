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
        root.addView(actionRow("Primary button", settings.primary) { settings.primary = it })
        root.addView(actionRow("Secondary button", settings.secondary) { settings.secondary = it })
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
            text = "The Focus button is left alone. If a pen button does nothing here, " +
                "Xiaomi may be using it for itself; the Pen Probe app shows what reaches apps."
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
