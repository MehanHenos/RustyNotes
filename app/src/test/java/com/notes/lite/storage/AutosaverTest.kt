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

    @Test
    fun continuousWritingIsSavedWithinMaxDelay() {
        val s = FakeScheduler(); var now = 0L
        val a = Autosaver(s, clock = { now }) { }
        a.onChanged()
        now = 14_000L
        a.onChanged()
        assertEquals(1_000L, s.lastDelay)
        now = 15_000L
        a.onChanged()
        assertEquals(0L, s.lastDelay)
    }

    @Test
    fun failedSaveKeepsChangePendingAndRetriesLater() {
        val s = FakeScheduler(); var saves = 0; var errors = 0; var fail = true
        val a = Autosaver(s, onError = { errors++ }) {
            saves++
            if (fail) throw java.io.IOException("disk full")
        }
        a.onChanged()
        s.fire()
        assertEquals(1, errors)
        assertEquals(15_000L, s.lastDelay)
        fail = false
        s.fire()
        assertEquals(2, saves)
        a.flush()
        assertEquals(2, saves)
    }

    @Test
    fun failedFlushDoesNotThrowAndStaysPending() {
        val s = FakeScheduler(); var saves = 0; var errors = 0; var fail = true
        val a = Autosaver(s, onError = { errors++ }) {
            saves++
            if (fail) throw java.io.IOException("disk full")
        }
        a.onChanged()
        a.flush()
        assertEquals(1, errors)
        fail = false
        a.flush()
        assertEquals(2, saves)
    }
}
