package com.notes.lite.ui

import com.notes.lite.model.PageStyle
import kotlin.math.ceil

private const val MAX_LINES = 5000

/** Multiples of [spacing] that fall inside [from]..[to], in order. Empty for a bad range or spacing. */
fun linesBetween(from: Float, to: Float, spacing: Float): List<Float> {
    if (spacing <= 0f || to < from || (to - from) / spacing > MAX_LINES) return emptyList()
    val lines = ArrayList<Float>()
    var k = ceil(from / spacing).toInt()
    while (k * spacing <= to) {
        lines.add(k * spacing)
        k++
    }
    return lines
}

/** Horizontal rules for lined and grid pages, none for blank. */
fun horizontalLines(style: PageStyle, from: Float, to: Float, spacing: Float): List<Float> =
    if (style == PageStyle.BLANK) emptyList() else linesBetween(from, to, spacing)

/** Vertical rules, grid pages only. */
fun verticalLines(style: PageStyle, from: Float, to: Float, spacing: Float): List<Float> =
    if (style == PageStyle.GRID) linesBetween(from, to, spacing) else emptyList()

/** Rule positions on a page [height] tall, excluding the edges. */
fun lineYPositions(style: PageStyle, height: Float, spacing: Float): List<Float> =
    horizontalLines(style, spacing, height, spacing).filter { it < height }

/** Column positions on a page [width] wide, excluding the edges (grid only). */
fun gridXPositions(style: PageStyle, width: Float, spacing: Float): List<Float> =
    verticalLines(style, spacing, width, spacing).filter { it < width }
