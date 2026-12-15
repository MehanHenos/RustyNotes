package com.notes.lite

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import com.notes.lite.pen.ButtonAction
import com.notes.lite.pen.ButtonMapper
import com.notes.lite.pen.PenSettings
import com.notes.lite.tools.ToolMode
import com.notes.lite.tools.ToolState
import com.notes.lite.tools.UndoStack
import com.notes.lite.ui.InkView
import com.notes.lite.ui.SettingsActivity
import com.notes.lite.ui.ToolbarView

class MainActivity : Activity() {
    private val tools = ToolState()
    private val undo = UndoStack()
    private val mapper = ButtonMapper()
    private lateinit var settings: PenSettings
    private lateinit var ink: InkView
    private lateinit var toolbar: ToolbarView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = PenSettings(this)
        ink = InkView(this)
        ink.onStrokeFinished = { undo.add(it) }
        ink.onStrokeErased = { index, _ -> undo.erase(index) }
        ink.buttonMapper = mapper
        ink.onButtonAction = ::runAction
        toolbar = ToolbarView(this, tools, ::applyTool, ::undoAction, ::redoAction, ::openSettings)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(toolbar)
        root.addView(ink, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        applyTool()
    }

    override fun onResume() {
        super.onResume()
        mapper.primary = settings.primary
        mapper.secondary = settings.secondary
        ink.filter.fingersEnabled = settings.fingersEnabled
    }

    private fun runAction(action: ButtonAction) {
        when (action) {
            ButtonAction.ERASER -> tools.mode = if (tools.mode == ToolMode.ERASER) ToolMode.PEN else ToolMode.ERASER
            ButtonAction.PEN -> tools.mode = ToolMode.PEN
            ButtonAction.UNDO -> undoAction()
            ButtonAction.REDO -> redoAction()
            ButtonAction.NEXT_COLOR -> {
                tools.mode = ToolMode.PEN
                tools.nextFavorite()
            }
        }
        applyTool()
        toolbar.refresh()
    }

    private fun applyTool() {
        ink.setBrush(tools.colorArgb, tools.width)
        ink.eraseMode = tools.mode == ToolMode.ERASER
    }

    private fun undoAction() {
        if (undo.undo() != null) ink.strokes = undo.current()
    }

    private fun redoAction() {
        if (undo.redo() != null) ink.strokes = undo.current()
    }

    private fun openSettings() = startActivity(Intent(this, SettingsActivity::class.java))
}
