package com.notes.lite

import android.app.Activity
import android.os.Bundle
import com.notes.lite.ui.InkView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(InkView(this))
    }
}
