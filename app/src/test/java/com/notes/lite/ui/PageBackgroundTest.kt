package com.notes.lite.ui

import com.notes.lite.model.PageStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageBackgroundTest {
    @Test
    fun blankHasNoLines() {
        assertTrue(lineYPositions(PageStyle.BLANK, 100f, 25f).isEmpty())
        assertTrue(gridXPositions(PageStyle.BLANK, 100f, 25f).isEmpty())
    }

    @Test
    fun linedSpacedEvenly() {
        assertEquals(listOf(25f, 50f, 75f), lineYPositions(PageStyle.LINED, 100f, 25f))
        assertTrue(gridXPositions(PageStyle.LINED, 100f, 25f).isEmpty())
    }

    @Test
    fun gridHasBothAxes() {
        assertEquals(listOf(25f, 50f, 75f), lineYPositions(PageStyle.GRID, 100f, 25f))
        assertEquals(listOf(20f, 40f), gridXPositions(PageStyle.GRID, 50f, 20f))
    }

    @Test
    fun nonPositiveSpacingGivesNothing() {
        assertTrue(lineYPositions(PageStyle.LINED, 100f, 0f).isEmpty())
        assertTrue(lineYPositions(PageStyle.GRID, 100f, -5f).isEmpty())
    }

    @Test
    fun linesBetweenCoversNegativeRange() {
        assertEquals(listOf(-50f, -25f, 0f, 25f), linesBetween(-60f, 30f, 25f))
    }
}
