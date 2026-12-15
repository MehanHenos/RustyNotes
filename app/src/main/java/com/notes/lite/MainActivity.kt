package com.notes.lite

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import com.notes.lite.tools.ToolMode
import com.notes.lite.tools.ToolState
import com.notes.lite.tools.UndoStack
import com.notes.lite.ui.InkView
import com.notes.lite.ui.ToolbarView

class MainActivity : Activity() {
    private val tools = ToolState()
    private val undo = UndoStack()
    private lateinit var ink: InkView
    private lateinit var toolbar: ToolbarView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ink = InkView(this)
        ink.onStrokeFinished = { undo.add(it) }
        ink.onStrokeErased = { index, _ -> undo.erase(index) }
        toolbar = ToolbarView(this, tools, ::applyTool, ::undoAction, ::redoAction)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(toolbar)
        root.addView(ink, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        applyTool()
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
}
