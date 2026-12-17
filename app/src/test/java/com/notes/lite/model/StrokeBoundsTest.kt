package com.notes.lite.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeBoundsTest {
    private val s = Stroke(0, 4f, listOf(Point(10f, 20f, 1f), Point(30f, 5f, 1f)))

    @Test
    fun boundsCoverAllPoints() {
        assertEquals(10f, s.minX)
        assertEquals(30f, s.maxX)
        assertEquals(5f, s.minY)
        assertEquals(20f, s.maxY)
    }

    @Test
    fun intersectsWhenViewOverlaps() = assertTrue(s.intersects(0f, 0f, 15f, 10f))

    @Test
    fun culledWhenViewIsFarAway() = assertFalse(s.intersects(100f, 100f, 200f, 200f))

    @Test
    fun strokeWidthCountsTowardsOverlap() {
        assertTrue(s.intersects(31f, 5f, 50f, 20f))
        assertFalse(s.intersects(33f, 5f, 50f, 20f))
    }

    @Test
    fun emptyStrokeNeverIntersects() =
        assertFalse(Stroke(0, 2f, emptyList()).intersects(-1e9f, -1e9f, 1e9f, 1e9f))
}
