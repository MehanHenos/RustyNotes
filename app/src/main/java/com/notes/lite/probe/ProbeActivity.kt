package com.notes.lite.probe

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Typeface
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.notes.lite.ui.padForSystemBars

/**
 * Diagnostic screen: shows one line per pen/touch/key event so we can see what the
 * Xiaomi Focus Pen buttons actually send to an app. Not part of the notes UI.
 */
class ProbeActivity : Activity() {
    private val lines = ArrayDeque<String>()
    private var moveCounter = 0
    private lateinit var logView: TextView
    private lateinit var scroll: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bar.addView(Button(this).apply {
            text = "Copy log"
            setOnClickListener { copyLog() }
        })
        bar.addView(Button(this).apply {
            text = "Clear"
            setOnClickListener { lines.clear(); render() }
        })
        logView = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            textSize = 11f
            text = "Hover the pen, press each pen button, touch the screen with the pen. Events appear here."
        }
        scroll = ScrollView(this).apply { addView(logView) }
        root.addView(bar)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.padForSystemBars()
        setContentView(root)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        record("TOUCH", ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        record("GENERIC", ev)
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun dispatchKeyEvent(ev: KeyEvent): Boolean {
        add(
            "KEY ${keyActionName(ev.action)} ${KeyEvent.keyCodeToString(ev.keyCode)} " +
                "repeat=${ev.repeatCount} src=0x${ev.source.toString(16)} t=${ev.eventTime}"
        )
        return super.dispatchKeyEvent(ev)
    }

    private fun record(kind: String, ev: MotionEvent) {
        val action = ev.actionMasked
        val isMove = action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_HOVER_MOVE
        if (isMove && ev.buttonState == lastButtons && (++moveCounter % 40) != 0) return
        lastButtons = ev.buttonState
        add(
            "$kind ${MotionEvent.actionToString(action)} tool=${toolName(ev.getToolType(0))} " +
                "buttons=${ev.buttonState} actionButton=${ev.actionButton} " +
                "p=${"%.2f".format(ev.pressure)} t=${ev.eventTime}"
        )
    }

    private var lastButtons = 0

    private fun toolName(type: Int) = when (type) {
        MotionEvent.TOOL_TYPE_FINGER -> "FINGER"
        MotionEvent.TOOL_TYPE_STYLUS -> "STYLUS"
        MotionEvent.TOOL_TYPE_ERASER -> "ERASER"
        MotionEvent.TOOL_TYPE_MOUSE -> "MOUSE"
        else -> "UNKNOWN($type)"
    }

    private fun keyActionName(action: Int) = when (action) {
        KeyEvent.ACTION_DOWN -> "DOWN"
        KeyEvent.ACTION_UP -> "UP"
        else -> "ACTION($action)"
    }

    private fun add(line: String) {
        lines.addLast(line)
        while (lines.size > 400) lines.removeFirst()
        render()
    }

    private fun render() {
        logView.text = lines.joinToString("\n")
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun copyLog() {
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("pen log", lines.joinToString("\n")))
        Toast.makeText(this, "Copied ${lines.size} lines", Toast.LENGTH_SHORT).show()
    }
}
