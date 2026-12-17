package com.notes.lite.storage

interface Scheduler {
    fun postDelayed(delayMs: Long, task: Runnable)
    fun cancel(task: Runnable)
}

/**
 * Saves [delayMs] after the last change, but never later than [maxDelayMs] after the first
 * unsaved change, so continuous writing is still saved. [flush] saves immediately. Idle when
 * nothing changed. A failed save keeps the change pending, reports through [onError], and
 * retries after [maxDelayMs].
 */
class Autosaver(
    private val scheduler: Scheduler,
    private val delayMs: Long = 3000L,
    private val maxDelayMs: Long = 15000L,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000L },
    private val onError: (Exception) -> Unit = {},
    private val save: () -> Unit
) {
    private var pending = false
    private var dirtySince = 0L
    private val task = Runnable { attemptSave() }

    fun onChanged() {
        val now = clock()
        if (!pending) {
            pending = true
            dirtySince = now
        }
        scheduler.cancel(task)
        scheduler.postDelayed(minOf(delayMs, maxOf(0L, dirtySince + maxDelayMs - now)), task)
    }

    fun flush() {
        if (!pending) return
        scheduler.cancel(task)
        attemptSave()
    }

    private fun attemptSave() {
        try {
            save()
            pending = false
        } catch (e: Exception) {
            onError(e)
            scheduler.cancel(task)
            scheduler.postDelayed(maxDelayMs, task)
        }
    }
}
