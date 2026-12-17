package com.notes.lite.pen

enum class ButtonAction { ERASER, UNDO, REDO, PEN, NEXT_COLOR }

/**
 * Turns stylus button-state changes into actions. Fires once per new press; holding a
 * button or releasing it fires nothing. Bit values match Android's BUTTON_STYLUS_PRIMARY (32)
 * and BUTTON_STYLUS_SECONDARY (64).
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

    companion object {
        const val PRIMARY_BIT = 1 shl 5
        const val SECONDARY_BIT = 1 shl 6
    }
}
