package com.notes.lite.pen

import org.junit.Assert.assertEquals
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
}
