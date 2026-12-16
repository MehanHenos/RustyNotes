package com.notes.lite.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import com.notes.lite.tools.ToolMode
import com.notes.lite.tools.ToolState

/** Simple top bar: undo, redo, eraser toggle, favorite colors, new color, thickness. */
class ToolbarView(
    context: Context,
    private val state: ToolState,
    private val onChange: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSettings: () -> Unit,
    onNotes: () -> Unit,
    onNewNote: () -> Unit
) : LinearLayout(context) {

    private val swatches = LinearLayout(context)
    private val eraserButton: Button

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(4), dp(12), dp(4))
        addView(button("Notes") { onNotes() })
        addView(button("New") { onNewNote() })
        addView(button("Undo") { onUndo() })
        addView(button("Redo") { onRedo() })
        eraserButton = button("Eraser") {
            state.mode = if (state.mode == ToolMode.ERASER) ToolMode.PEN else ToolMode.ERASER
            onChange()
            refresh()
        }
        addView(eraserButton)
        addView(swatches)
        addView(button("+ Color") {
            ColorPickerDialog.show(context) { color ->
                state.addFavorite(color)
                state.colorArgb = color
                state.mode = ToolMode.PEN
                onChange()
                refresh()
            }
        })
        addView(button("Settings") { onSettings() })
        addView(SeekBar(context).apply {
            max = 23
            progress = state.width.toInt() - 1
            layoutParams = LayoutParams(dp(160), LayoutParams.WRAP_CONTENT)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                    state.width = (value + 1).toFloat()
                    onChange()
                }

                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        })
        refresh()
    }

    /** Re-reads the tool state (call after it changed from outside, e.g. a pen button). */
    fun refresh() {
        swatches.removeAllViews()
        for (color in state.favorites) {
            val selected = color == state.colorArgb && state.mode == ToolMode.PEN
            swatches.addView(View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    setStroke(dp(if (selected) 3 else 1), if (selected) Color.DKGRAY else Color.LTGRAY)
                }
                layoutParams = LayoutParams(dp(36), dp(36)).apply { setMargins(dp(4), 0, dp(4), 0) }
                setOnClickListener {
                    state.colorArgb = color
                    state.mode = ToolMode.PEN
                    onChange()
                    refresh()
                }
            })
        }
        eraserButton.text = if (state.mode == ToolMode.ERASER) "Eraser: ON" else "Eraser"
    }

    private fun button(label: String, onClick: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
