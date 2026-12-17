package com.notes.lite.ui

enum class AppTheme { DARK, PAPER }

data class ThemeColors(val background: Int, val line: Int, val toolbar: Int)

private val DARK_COLORS = ThemeColors(0xFF1E1E1E.toInt(), 0xFF3A3A3A.toInt(), 0xFF2B2B2B.toInt())
private val PAPER_COLORS = ThemeColors(0xFFFAF3E0.toInt(), 0xFFDCCFB0.toInt(), 0xFFEDE3C9.toInt())

fun colorsFor(theme: AppTheme): ThemeColors = when (theme) {
    AppTheme.DARK -> DARK_COLORS
    AppTheme.PAPER -> PAPER_COLORS
}

/**
 * Ink is stored with the colour it was drawn in. Pure black would vanish on the dark page,
 * so it is shown light there; the saved note is not changed.
 */
fun displayColor(theme: AppTheme, ink: Int): Int =
    if (theme == AppTheme.DARK && ink == 0xFF000000.toInt()) 0xFFEEEEEE.toInt() else ink
