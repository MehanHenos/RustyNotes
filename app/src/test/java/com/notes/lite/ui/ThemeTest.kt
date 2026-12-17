package com.notes.lite.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemeTest {
    @Test
    fun paperAndDarkBackgroundsDiffer() {
        assertNotEquals(colorsFor(AppTheme.DARK).background, colorsFor(AppTheme.PAPER).background)
    }

    @Test
    fun darkShowsBlackInkAsLight() {
        assertEquals(0xFFEEEEEE.toInt(), displayColor(AppTheme.DARK, 0xFF000000.toInt()))
    }

    @Test
    fun paperKeepsBlackInk() {
        assertEquals(0xFF000000.toInt(), displayColor(AppTheme.PAPER, 0xFF000000.toInt()))
    }

    @Test
    fun otherColorsUnchangedOnDark() {
        assertEquals(0xFFC62828.toInt(), displayColor(AppTheme.DARK, 0xFFC62828.toInt()))
    }
}
