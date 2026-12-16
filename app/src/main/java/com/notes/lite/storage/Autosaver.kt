package com.notes.lite.storage

interface Scheduler {
    fun postDelayed(delayMs: Long, task: Runnable)
    fun cancel(task: Runnable)
}

/** Saves [delayMs] after the last change, or immediately on [flush]. Idle when nothing changed. */
class Autosaver(
    private val scheduler: Scheduler,
    private val delayMs: Long = 3000L,
    private val save: () -> Unit
) {
    private var pending = false
    private val task = Runnable {
        pending = false
        save()
    }

    fun onChanged() {
        scheduler.cancel(task)
        pending = true
        scheduler.postDelayed(delayMs, task)
    }

    fun flush() {
        if (!pending) return
        scheduler.cancel(task)
        pending = false
        save()
    }
}
