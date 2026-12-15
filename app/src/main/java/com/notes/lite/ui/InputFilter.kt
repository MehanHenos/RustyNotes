package com.notes.lite.ui

enum class Source { PEN, FINGER, ERASER_END }

enum class Action { DRAW, NAVIGATE, IGNORE }

/** Palm rejection rule: the pen draws; fingers only navigate, and only when the pen is away. */
class InputFilter {
    var fingersEnabled: Boolean = true

    fun accept(source: Source, penHoveringOrDown: Boolean): Action = when (source) {
        Source.PEN, Source.ERASER_END -> Action.DRAW
        Source.FINGER -> if (!fingersEnabled || penHoveringOrDown) Action.IGNORE else Action.NAVIGATE
    }
}
