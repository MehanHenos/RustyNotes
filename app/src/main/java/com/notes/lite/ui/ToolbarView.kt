package com.notes.lite.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import com.notes.lite.model.PageStyle
import com.notes.lite.tools.ToolMode
import com.notes.lite.tools.ToolState

/**
 * Top bar: notes, new note, undo, redo, eraser, favorite colors, new color, page style, settings
 * and a size slider (pen width, or eraser size while the eraser is on). Scrolls sideways if the
 * screen is too narrow.
 */
class ToolbarView(
    context: Context,
    private val state: ToolState,
    private val onChange: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSettings: () -> Unit,
    onNotes: () -> Unit,
    onNewNote: () -> Unit,
    onPageStyle: () -> Unit
) : HorizontalScrollView(context) {

    private val row = LinearLayout(context)
    private val swatches = LinearLayout(context)
    private val eraserButton: Button
    private val pageButton: Button
    private val sizeBar: SeekBar

    var theme: AppTheme = AppTheme.PAPER
        set(value) {
            if (field == value) return
            field = value
            setBackgroundColor(colorsFor(value).toolbar)
            refresh()
        }

    var pageStyle: PageStyle = PageStyle.BLANK
        set(value) {
            field = value
            pageButton.text = pageLabel(value)
        }

    init {
        isHorizontalScrollBarEnabled = false
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(12), dp(4), dp(12), dp(4))
        addView(row)

        row.addView(button("Notes") { onNotes() })
        row.addView(button("New") { onNewNote() })
        row.addView(button("Undo") { onUndo() })
        row.addView(button("Redo") { onRedo() })
        eraserButton = button("Eraser") {
            state.mode = if (state.mode == ToolMode.ERASER) ToolMode.PEN else ToolMode.ERASER
            onChange()
            refresh()
        }
        row.addView(eraserButton)
        row.addView(swatches)
        row.addView(button("+ Color") {
            ColorPickerDialog.show(context) { color ->
                state.addFavorite(color)
                state.pickColor(color)
                onChange()
                refresh()
            }
        })
        pageButton = button(pageLabel(pageStyle)) { onPageStyle() }
        row.addView(pageButton)
        row.addView(button("Settings") { onSettings() })
        sizeBar = SeekBar(context).apply {
            max = MAX_SIZE - 1
            layoutParams = LinearLayout.LayoutParams(dp(160), LinearLayout.LayoutParams.WRAP_CONTENT)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {}
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {
                    state.width = (bar.progress + 1).toFloat()
                    onChange()
                }
            })
        }
        row.addView(sizeBar)

        setBackgroundColor(colorsFor(theme).toolbar)
        refresh()
    }

    /** Re-reads the tool state (call after it changed from outside, e.g. a pen button). */
    fun refresh() {
        swatches.removeAllViews()
        val ring = if (theme == AppTheme.DARK) Color.WHITE else Color.DKGRAY
        for (color in state.favorites) {
            val selected = color == state.colorArgb && state.mode == ToolMode.PEN
            swatches.addView(View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(displayColor(theme, color))
                    setStroke(dp(if (selected) 3 else 1), if (selected) ring else Color.GRAY)
                }
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                    setMargins(dp(4), 0, dp(4), 0)
                }
                setOnClickListener {
                    state.pickColor(color)
                    onChange()
                    refresh()
                }
            })
        }
        eraserButton.text = if (state.mode == ToolMode.ERASER) "Eraser: ON" else "Eraser"
        sizeBar.progress = (state.width.toInt() - 1).coerceIn(0, MAX_SIZE - 1)
    }

    private fun pageLabel(style: PageStyle) = "Page: " + when (style) {
        PageStyle.BLANK -> "Blank"
        PageStyle.LINED -> "Lined"
        PageStyle.GRID -> "Grid"
    }

    private fun button(label: String, onClick: () -> Unit) = Button(context).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private companion object {
        const val MAX_SIZE = 32
    }
}
