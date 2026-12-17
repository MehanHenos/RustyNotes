package com.notes.lite.tools

enum class ToolMode { PEN, ERASER }

/** Tiny storage seam so tool memory can be tested without Android. */
interface KeyValueStore {
    fun getString(key: String, default: String?): String?
    fun putString(key: String, value: String)
}

/**
 * Current tool, brush memory and favorite colors. The pen and the eraser each remember their own
 * color and width; [colorArgb] and [width] always refer to the tool in [mode]. With a [store],
 * everything survives restarts.
 */
class ToolState(
    initialFavorites: List<Int> = DEFAULT_FAVORITES,
    private val store: KeyValueStore? = null
) {
    private class Brush(var color: Int, var width: Float)

    private val pen = Brush(DEFAULT_FAVORITES[0], DEFAULT_PEN_WIDTH)
    private val eraser = Brush(0, DEFAULT_ERASER_WIDTH)
    private val favoriteList = ArrayList<Int>()

    var mode: ToolMode = ToolMode.PEN

    var colorArgb: Int
        get() = current().color
        set(value) {
            current().color = value
            store?.putString(key("color"), value.toString())
        }

    var width: Float
        get() = current().width
        set(value) {
            current().width = value
            store?.putString(key("width"), value.toString())
        }

    val penColor: Int get() = pen.color
    val penWidth: Float get() = pen.width
    val eraserWidth: Float get() = eraser.width
    val favorites: List<Int> get() = favoriteList

    init {
        load(pen, "pen")
        load(eraser, "eraser")
        val saved = store?.getString("favorites", null)?.split(",")?.map { it.toIntOrNull() }
        if (saved != null && saved.isNotEmpty() && saved.none { it == null }) {
            favoriteList.addAll(saved.filterNotNull().take(MAX_FAVORITES))
        } else {
            favoriteList.addAll(initialFavorites.take(MAX_FAVORITES))
        }
    }

    /** Switches to the pen and sets its color. */
    fun pickColor(color: Int) {
        mode = ToolMode.PEN
        colorArgb = color
    }

    /** Adds a favorite; when the row is full the oldest one drops off. */
    fun addFavorite(color: Int) {
        if (color in favoriteList) return
        if (favoriteList.size == MAX_FAVORITES) favoriteList.removeAt(0)
        favoriteList.add(color)
        store?.putString("favorites", favoriteList.joinToString(","))
    }

    /** Pen switches to the next favorite color, wrapping around. */
    fun nextFavorite() {
        if (favoriteList.isEmpty()) return
        val i = favoriteList.indexOf(pen.color)
        pickColor(favoriteList[(i + 1) % favoriteList.size])
    }

    private fun current() = if (mode == ToolMode.PEN) pen else eraser

    private fun key(name: String) = (if (mode == ToolMode.PEN) "pen_" else "eraser_") + name

    private fun load(brush: Brush, prefix: String) {
        store?.getString("${prefix}_color", null)?.toIntOrNull()?.let { brush.color = it }
        store?.getString("${prefix}_width", null)?.toFloatOrNull()?.takeIf { it > 0f }?.let { brush.width = it }
    }

    companion object {
        const val MAX_FAVORITES = 5
        const val DEFAULT_PEN_WIDTH = 4f
        const val DEFAULT_ERASER_WIDTH = 14f
        val DEFAULT_FAVORITES = listOf(
            0xFF000000.toInt(), 0xFF1565C0.toInt(), 0xFFC62828.toInt(), 0xFF2E7D32.toInt()
        )
    }
}
