package com.notes.lite.pen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ButtonMapperTest {
    private val primary = ButtonMapper.PRIMARY_BIT
    private val secondary = ButtonMapper.SECONDARY_BIT

    @Test
    fun primaryPressFiresPrimaryAction() {
        assertEquals(listOf(ButtonAction.ERASER), ButtonMapper().onButtonsChanged(0, primary))
    }

    @Test
    fun secondaryPressFiresSecondaryAction() {
        assertEquals(listOf(ButtonAction.UNDO), ButtonMapper().onButtonsChanged(0, secondary))
    }

    @Test
    fun holdDoesNotRepeat() {
        assertTrue(ButtonMapper().onButtonsChanged(primary, primary).isEmpty())
    }

    @Test
    fun releaseFiresNothing() {
        assertTrue(ButtonMapper().onButtonsChanged(primary, 0).isEmpty())
    }

    @Test
    fun bothPressedFiresBoth() {
        assertEquals(
            listOf(ButtonAction.ERASER, ButtonAction.UNDO),
            ButtonMapper().onButtonsChanged(0, primary or secondary)
        )
    }

    @Test
    fun remapChangesAction() {
        val m = ButtonMapper().apply { primary = ButtonAction.REDO }
        assertEquals(listOf(ButtonAction.REDO), m.onButtonsChanged(0, ButtonMapper.PRIMARY_BIT))
    }

    @Test
    fun unrelatedButtonBitsAreIgnored() {
        assertTrue(ButtonMapper().onButtonsChanged(0, 1 or 2 or 4).isEmpty())
    }

    // The Xiaomi Focus Pen sends its buttons as Page Down / Page Up key presses (seen in the Pen Probe log).
    @Test
    fun pageDownKeyFiresPrimaryAction() {
        assertEquals(ButtonAction.ERASER, ButtonMapper().onKeyDown(ButtonMapper.KEY_PAGE_DOWN, 0))
    }

    @Test
    fun pageUpKeyFiresSecondaryAction() {
        assertEquals(ButtonAction.UNDO, ButtonMapper().onKeyDown(ButtonMapper.KEY_PAGE_UP, 0))
    }

    @Test
    fun heldKeyDoesNotRepeat() {
        assertNull(ButtonMapper().onKeyDown(ButtonMapper.KEY_PAGE_DOWN, 1))
    }

    @Test
    fun otherKeysAreNotPenKeys() {
        val m = ButtonMapper()
        assertTrue(m.isPenKey(ButtonMapper.KEY_PAGE_UP))
        assertTrue(m.isPenKey(ButtonMapper.KEY_PAGE_DOWN))
        assertFalse(m.isPenKey(29))
        assertNull(m.onKeyDown(29, 0))
    }

    @Test
    fun remapAppliesToKeys() {
        val m = ButtonMapper().apply { primary = ButtonAction.NEXT_COLOR; secondary = ButtonAction.REDO }
        assertEquals(ButtonAction.NEXT_COLOR, m.onKeyDown(ButtonMapper.KEY_PAGE_DOWN, 0))
        assertEquals(ButtonAction.REDO, m.onKeyDown(ButtonMapper.KEY_PAGE_UP, 0))
    }
}
