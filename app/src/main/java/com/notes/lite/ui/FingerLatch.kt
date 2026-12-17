package com.notes.lite.ui

/**
 * Decides once per finger gesture whether it may scroll/zoom, instead of per event.
 * A palm that lands while the pen is near stays ignored until it lifts, even if the pen
 * leaves meanwhile; a finger gesture that is running stops as soon as the pen comes near.
 */
class FingerLatch(private val filter: InputFilter) {
    private var allowed = false

    fun navigates(isDown: Boolean, isUp: Boolean, penNear: Boolean): Boolean {
        if (isDown) allowed = filter.accept(Source.FINGER, penNear) == Action.NAVIGATE
        val navigate = allowed && filter.accept(Source.FINGER, penNear) == Action.NAVIGATE
        if (isUp) allowed = false
        return navigate
    }

    fun reset() {
        allowed = false
    }
}
