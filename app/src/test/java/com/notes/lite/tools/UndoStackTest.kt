package com.notes.lite.tools

import com.notes.lite.model.Point
import com.notes.lite.model.Stroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UndoStackTest {
    private fun stroke(tag: Int) = Stroke(tag, 2f, listOf(Point(tag.toFloat(), 0f, 0.5f)))

    @Test
    fun undoRemovesLastStroke() {
        val u = UndoStack()
        u.add(stroke(1)); u.add(stroke(2))
        assertEquals(stroke(2), u.undo())
        assertEquals(listOf(stroke(1)), u.current())
    }

    @Test
    fun redoRestoresIt() {
        val u = UndoStack()
        u.add(stroke(1)); u.add(stroke(2))
        u.undo()
        assertEquals(stroke(2), u.redo())
        assertEquals(listOf(stroke(1), stroke(2)), u.current())
    }

    @Test
    fun newStrokeClearsRedo() {
        val u = UndoStack()
        u.add(stroke(1)); u.undo()
        u.add(stroke(3))
        assertNull(u.redo())
        assertEquals(listOf(stroke(3)), u.current())
    }

    @Test
    fun undoOnEmptyReturnsNull() {
        val u = UndoStack()
        assertNull(u.undo())
        assertNull(u.redo())
    }

    @Test
    fun undoRestoresErasedStrokeAtItsPosition() {
        val u = UndoStack()
        u.add(stroke(1)); u.add(stroke(2)); u.add(stroke(3))
        assertEquals(stroke(2), u.erase(1))
        assertEquals(listOf(stroke(1), stroke(3)), u.current())
        assertEquals(stroke(2), u.undo())
        assertEquals(listOf(stroke(1), stroke(2), stroke(3)), u.current())
        assertEquals(stroke(2), u.redo())
        assertEquals(listOf(stroke(1), stroke(3)), u.current())
    }

    @Test
    fun eraseOutOfRangeDoesNothing() {
        val u = UndoStack()
        u.add(stroke(1))
        assertNull(u.erase(5))
        assertEquals(listOf(stroke(1)), u.current())
    }

    @Test
    fun loadReplacesContentAndClearsHistory() {
        val u = UndoStack()
        u.add(stroke(1))
        u.load(listOf(stroke(7), stroke(8)))
        assertEquals(listOf(stroke(7), stroke(8)), u.current())
        assertNull(u.redo())
    }
}
