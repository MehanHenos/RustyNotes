package com.notes.lite.tools

import com.notes.lite.model.Stroke
import kotlin.math.hypot

/** True when (x, y) is within [radius] (plus half the stroke width) of the stroke. */
fun strokeHit(stroke: Stroke, x: Float, y: Float, radius: Float): Boolean {
    val reach = radius + stroke.width / 2f
    val pts = stroke.points
    if (pts.isEmpty()) return false
    if (x < stroke.minX - reach || x > stroke.maxX + reach || y < stroke.minY - reach || y > stroke.maxY + reach) {
        return false
    }
    if (pts.size == 1) return hypot(x - pts[0].x, y - pts[0].y) <= reach
    for (i in 1 until pts.size) {
        if (distanceToSegment(x, y, pts[i - 1].x, pts[i - 1].y, pts[i].x, pts[i].y) <= reach) return true
    }
    return false
}

private fun distanceToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax
    val dy = by - ay
    val len2 = dx * dx + dy * dy
    if (len2 == 0f) return hypot(px - ax, py - ay)
    val t = (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0f, 1f)
    return hypot(px - (ax + t * dx), py - (ay + t * dy))
}
