package com.notes.lite.model

data class Point(val x: Float, val y: Float, val pressure: Float)

data class Stroke(val colorArgb: Int, val width: Float, val points: List<Point>) {
    // Bounding box, computed once on first use (the points never change).
    private val box: FloatArray by lazy(LazyThreadSafetyMode.NONE) {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
        floatArrayOf(minX, minY, maxX, maxY)
    }

    val minX: Float get() = box[0]
    val minY: Float get() = box[1]
    val maxX: Float get() = box[2]
    val maxY: Float get() = box[3]

    /** True if any part of the stroke (including its thickness) can fall inside the rectangle. */
    fun intersects(left: Float, top: Float, right: Float, bottom: Float): Boolean {
        if (points.isEmpty()) return false
        val reach = width * MAX_WIDTH_FACTOR / 2f
        return maxX + reach >= left && minX - reach <= right && maxY + reach >= top && minY - reach <= bottom
    }

    private companion object {
        // Pressure can widen a stroke up to 1.2 times its base width.
        const val MAX_WIDTH_FACTOR = 1.2f
    }
}
