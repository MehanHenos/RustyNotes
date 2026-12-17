package com.notes.lite.pen

enum class ButtonAction { ERASER, UNDO, REDO, PEN, NEXT_COLOR }

/**
 * Turns pen button presses into actions. Fires once per press; holding or releasing fires nothing.
 *
 * Two ways a pen can report buttons: as stylus button bits on touch events (bit values match
 * Android's BUTTON_STYLUS_PRIMARY = 32 and BUTTON_STYLUS_SECONDARY = 64), or, like the Xiaomi
 * Focus Pen in the Pen Probe log, as Page Down / Page Up key presses. Page Down uses the
 * [primary] action and Page Up the [secondary] one.
 */
class ButtonMapper {
    var primary: ButtonAction = ButtonAction.ERASER
    var secondary: ButtonAction = ButtonAction.UNDO

    fun onButtonsChanged(pressedBefore: Int, pressedNow: Int): List<ButtonAction> {
        val newly = pressedNow and pressedBefore.inv()
        val actions = ArrayList<ButtonAction>(2)
        if (newly and PRIMARY_BIT != 0) actions.add(primary)
        if (newly and SECONDARY_BIT != 0) actions.add(secondary)
        return actions
    }

    fun isPenKey(keyCode: Int): Boolean = keyCode == KEY_PAGE_DOWN || keyCode == KEY_PAGE_UP

    /** Action for a key-down of a pen button, or null for other keys and for auto-repeat. */
    fun onKeyDown(keyCode: Int, repeatCount: Int): ButtonAction? {
        if (repeatCount != 0) return null
        return when (keyCode) {
            KEY_PAGE_DOWN -> primary
            KEY_PAGE_UP -> secondary
            else -> null
        }
    }

    companion object {
        const val KEY_PAGE_UP = 92      // android.view.KeyEvent.KEYCODE_PAGE_UP
        const val KEY_PAGE_DOWN = 93    // android.view.KeyEvent.KEYCODE_PAGE_DOWN
        const val PRIMARY_BIT = 1 shl 5
        const val SECONDARY_BIT = 1 shl 6
    }
}
