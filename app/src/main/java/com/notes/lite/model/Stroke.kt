package com.notes.lite.model

data class Point(val x: Float, val y: Float, val pressure: Float)

data class Stroke(val colorArgb: Int, val width: Float, val points: List<Point>)
