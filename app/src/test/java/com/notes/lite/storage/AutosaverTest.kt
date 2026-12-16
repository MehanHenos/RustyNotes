package com.notes.lite.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class AutosaverTest {
    private class FakeScheduler : Scheduler {
        var task: Runnable? = null
        var lastDelay = -1L
        var postCount = 0
        override fun postDelayed(delayMs: Long, task: Runnable) {
            this.task = task; lastDelay = delayMs; postCount++
        }
        override fun cancel(task: Runnable) {
            if (this.task === task) this.task = null
        }
        fun fire() { val t = task; task = null; t?.run() }
    }

    @Test
    fun savesThreeSecondsAfterLastChange() {
        val s = FakeScheduler(); var saves = 0
        val a = Autosaver(s) { saves++ }
        a.onChanged(); a.onChanged(); a.onChanged()
        assertEquals(3000L, s.lastDelay)
        assertEquals(0, saves)
        s.fire()
        assertEquals(1, saves)
    }

    @Test
    fun flushSavesPendingChangeOnce() {
        val s = FakeScheduler(); var saves = 0
        val a = Autosaver(s) { saves++ }
        a.onChanged()
        a.flush(); a.flush()
        assertEquals(1, saves)
        s.fire()
        assertEquals(1, saves)
    }

    @Test
    fun flushWithNothingPendingDoesNothing() {
        val s = FakeScheduler(); var saves = 0
        Autosaver(s) { saves++ }.flush()
        assertEquals(0, saves)
    }
}
