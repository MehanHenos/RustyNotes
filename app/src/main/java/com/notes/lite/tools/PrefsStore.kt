package com.notes.lite.tools

import android.content.Context

class PrefsStore(context: Context) : KeyValueStore {
    private val prefs = context.getSharedPreferences("tools", Context.MODE_PRIVATE)

    override fun getString(key: String, default: String?): String? = prefs.getString(key, default)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}
