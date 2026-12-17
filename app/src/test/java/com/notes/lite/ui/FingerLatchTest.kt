package com.notes.lite.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FingerLatchTest {
    private fun latch(fingers: Boolean = true) = FingerLatch(InputFilter().apply { fingersEnabled = fingers })

    @Test
    fun palmThatLandedNearPenStaysIgnoredAfterPenLeaves() {
        val l = latch()
        assertFalse(l.navigates(isDown = true, isUp = false, penNear = true))
        assertFalse(l.navigates(isDown = false, isUp = false, penNear = false))
    }

    @Test
    fun fingerGestureStopsWhenPenArrives() {
        val l = latch()
        assertTrue(l.navigates(isDown = true, isUp = false, penNear = false))
        assertTrue(l.navigates(isDown = false, isUp = false, penNear = false))
        assertFalse(l.navigates(isDown = false, isUp = false, penNear = true))
    }

    @Test
    fun nextGestureStartsFresh() {
        val l = latch()
        assertFalse(l.navigates(isDown = true, isUp = false, penNear = true))
        l.navigates(isDown = false, isUp = true, penNear = true)
        assertTrue(l.navigates(isDown = true, isUp = false, penNear = false))
    }

    @Test
    fun disabledFingersNeverNavigate() {
        val l = latch(fingers = false)
        assertFalse(l.navigates(isDown = true, isUp = false, penNear = false))
        assertFalse(l.navigates(isDown = false, isUp = false, penNear = false))
    }

    @Test
    fun resetEndsTheGesture() {
        val l = latch()
        assertTrue(l.navigates(isDown = true, isUp = false, penNear = false))
        l.reset()
        assertFalse(l.navigates(isDown = false, isUp = false, penNear = false))
    }
}
