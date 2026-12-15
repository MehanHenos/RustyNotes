package com.notes.lite.pen

import android.content.Context

/** Saved settings: which action each pen button does, and whether fingers may scroll/zoom. */
class PenSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var primary: ButtonAction
        get() = read("primary", ButtonAction.ERASER)
        set(v) = prefs.edit().putString("primary", v.name).apply()

    var secondary: ButtonAction
        get() = read("secondary", ButtonAction.UNDO)
        set(v) = prefs.edit().putString("secondary", v.name).apply()

    var fingersEnabled: Boolean
        get() = prefs.getBoolean("fingers", true)
        set(v) = prefs.edit().putBoolean("fingers", v).apply()

    private fun read(key: String, default: ButtonAction): ButtonAction =
        prefs.getString(key, null)?.let { name -> ButtonAction.values().firstOrNull { it.name == name } } ?: default
}
