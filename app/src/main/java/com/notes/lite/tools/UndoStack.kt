package com.notes.lite.tools

import com.notes.lite.model.Stroke

/** Stroke list with undo/redo for both drawing and erasing. */
class UndoStack {
    private sealed class Op {
        data class Add(val stroke: Stroke) : Op()
        data class Erase(val index: Int, val stroke: Stroke) : Op()
    }

    private val strokes = ArrayList<Stroke>()
    private val done = ArrayList<Op>()
    private val undone = ArrayList<Op>()

    fun add(stroke: Stroke) {
        strokes.add(stroke)
        done.add(Op.Add(stroke))
        undone.clear()
    }

    /** Removes the stroke at [index] (eraser). Returns it, or null if out of range. */
    fun erase(index: Int): Stroke? {
        if (index !in strokes.indices) return null
        val stroke = strokes.removeAt(index)
        done.add(Op.Erase(index, stroke))
        undone.clear()
        return stroke
    }

    fun undo(): Stroke? {
        val op = done.removeLastOrNull() ?: return null
        when (op) {
            is Op.Add -> strokes.removeAt(strokes.lastIndex)
            is Op.Erase -> strokes.add(op.index, op.stroke)
        }
        undone.add(op)
        return when (op) {
            is Op.Add -> op.stroke
            is Op.Erase -> op.stroke
        }
    }

    fun redo(): Stroke? {
        val op = undone.removeLastOrNull() ?: return null
        when (op) {
            is Op.Add -> strokes.add(op.stroke)
            is Op.Erase -> strokes.removeAt(op.index)
        }
        done.add(op)
        return when (op) {
            is Op.Add -> op.stroke
            is Op.Erase -> op.stroke
        }
    }

    fun current(): List<Stroke> = ArrayList(strokes)

    /** Replaces the content (e.g. when a saved note is opened) and forgets history. */
    fun load(list: List<Stroke>) {
        strokes.clear()
        strokes.addAll(list)
        done.clear()
        undone.clear()
    }
}
