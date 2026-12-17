package com.notes.lite.tools

import com.notes.lite.model.Point
import com.notes.lite.model.Stroke
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EraserHitTest {
    private val line = Stroke(0, 2f, listOf(Point(0f, 0f, 1f), Point(100f, 0f, 1f)))

    @Test
    fun hitsNearEndpoint() = assertTrue(strokeHit(line, 3f, 3f, 5f))

    @Test
    fun hitsNearMiddleOfLongSegment() = assertTrue(strokeHit(line, 50f, 4f, 5f))

    @Test
    fun missesFarAway() = assertFalse(strokeHit(line, 50f, 40f, 5f))

    @Test
    fun singlePointStrokeIsHitNearby() {
        val dot = Stroke(0, 4f, listOf(Point(10f, 10f, 1f)))
        assertTrue(strokeHit(dot, 12f, 10f, 3f))
        assertFalse(strokeHit(dot, 30f, 30f, 3f))
    }

    @Test
    fun emptyStrokeIsNeverHit() = assertFalse(strokeHit(Stroke(0, 2f, emptyList()), 0f, 0f, 50f))

    @Test
    fun justOutsideBoundingBoxReachMisses() = assertFalse(strokeHit(line, 106.5f, 0f, 5f))
}
