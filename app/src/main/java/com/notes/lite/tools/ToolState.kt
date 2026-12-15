package com.notes.lite.tools

enum class ToolMode { PEN, ERASER }

class ToolState(initialFavorites: List<Int> = DEFAULT_FAVORITES) {
    var mode: ToolMode = ToolMode.PEN
    var colorArgb: Int = DEFAULT_FAVORITES[0]
    var width: Float = 4f

    private val favoriteList = ArrayList(initialFavorites.take(MAX_FAVORITES))
    val favorites: List<Int> get() = favoriteList

    /** Adds a favorite; when the row is full the oldest one drops off. */
    fun addFavorite(color: Int) {
        if (color in favoriteList) return
        if (favoriteList.size == MAX_FAVORITES) favoriteList.removeAt(0)
        favoriteList.add(color)
    }

    fun nextFavorite() {
        if (favoriteList.isEmpty()) return
        val i = favoriteList.indexOf(colorArgb)
        colorArgb = favoriteList[(i + 1) % favoriteList.size]
    }

    companion object {
        const val MAX_FAVORITES = 5
        val DEFAULT_FAVORITES = listOf(
            0xFF000000.toInt(), 0xFF1565C0.toInt(), 0xFFC62828.toInt(), 0xFF2E7D32.toInt()
        )
    }
}
