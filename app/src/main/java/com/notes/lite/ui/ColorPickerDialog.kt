package com.notes.lite.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/** Small hue / saturation / brightness picker. */
object ColorPickerDialog {
    fun show(context: Context, onPicked: (Int) -> Unit) {
        val hsv = floatArrayOf(220f, 0.9f, 0.8f)
        val preview = View(context)
        fun update() = preview.setBackgroundColor(Color.HSVToColor(hsv))

        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
        }
        layout.addView(preview, LinearLayout.LayoutParams(-1, 120))

        fun slider(label: String, max: Int, start: Int, set: (Int) -> Unit) {
            layout.addView(TextView(context).apply { text = label })
            layout.addView(SeekBar(context).apply {
                this.max = max
                progress = start
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                        set(value)
                        update()
                    }

                    override fun onStartTrackingTouch(bar: SeekBar) {}
                    override fun onStopTrackingTouch(bar: SeekBar) {}
                })
            })
        }
        slider("Hue", 360, hsv[0].toInt()) { hsv[0] = it.toFloat() }
        slider("Saturation", 100, (hsv[1] * 100).toInt()) { hsv[1] = it / 100f }
        slider("Brightness", 100, (hsv[2] * 100).toInt()) { hsv[2] = it / 100f }
        update()

        AlertDialog.Builder(context)
            .setTitle("Pick a color")
            .setView(layout)
            .setPositiveButton("Add") { _, _ -> onPicked(Color.HSVToColor(hsv)) }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
