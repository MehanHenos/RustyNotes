package com.notes.lite.ui

import android.view.View
import android.view.WindowInsets

/**
 * Android 15 draws apps edge to edge, which would put the top bar under the status bar.
 * Pads this view by the system bars (plus [extra]) whenever the system reports them.
 */
fun View.padForSystemBars(extra: Int = 0) {
    setOnApplyWindowInsetsListener { v, insets ->
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        v.setPadding(bars.left + extra, bars.top + extra, bars.right + extra, bars.bottom + extra)
        WindowInsets.CONSUMED
    }
}
