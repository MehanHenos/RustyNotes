package com.notes.lite.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class InputFilterTest {
    @Test
    fun penDraws() {
        assertEquals(Action.DRAW, InputFilter().accept(Source.PEN, penHoveringOrDown = true))
    }

    @Test
    fun fingerIgnoredWhilePenNearby() {
        assertEquals(Action.IGNORE, InputFilter().accept(Source.FINGER, penHoveringOrDown = true))
    }

    @Test
    fun fingerNavigatesWhenPenAway() {
        assertEquals(Action.NAVIGATE, InputFilter().accept(Source.FINGER, penHoveringOrDown = false))
    }

    @Test
    fun fingerIgnoredWhenToggledOff() {
        val filter = InputFilter().apply { fingersEnabled = false }
        assertEquals(Action.IGNORE, filter.accept(Source.FINGER, penHoveringOrDown = false))
    }
}
