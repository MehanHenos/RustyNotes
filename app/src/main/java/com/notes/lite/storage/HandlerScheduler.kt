package com.notes.lite.storage

import android.os.Handler
import android.os.Looper

/** Main-thread scheduler on uptime, so it never wakes a sleeping device. */
class HandlerScheduler : Scheduler {
    private val handler = Handler(Looper.getMainLooper())
    override fun postDelayed(delayMs: Long, task: Runnable) {
        handler.postDelayed(task, delayMs)
    }

    override fun cancel(task: Runnable) {
        handler.removeCallbacks(task)
    }
}
