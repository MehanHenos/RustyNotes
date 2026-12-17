package com.notes.lite.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolStateMemoryTest {
    private class FakeStore : KeyValueStore {
        val map = HashMap<String, String>()
        override fun getString(key: String, default: String?): String? = map[key] ?: default
        override fun putString(key: String, value: String) { map[key] = value }
    }

    @Test
    fun penAndEraserKeepSeparateWidths() {
        val s = ToolState()
        s.width = 9f
        s.mode = ToolMode.ERASER
        s.width = 20f
        s.mode = ToolMode.PEN
        assertEquals(9f, s.width)
        s.mode = ToolMode.ERASER
        assertEquals(20f, s.width)
    }

    @Test
    fun penAndEraserKeepSeparateColors() {
        val s = ToolState()
        s.colorArgb = 0xFF111111.toInt()
        s.mode = ToolMode.ERASER
        s.colorArgb = 0xFF222222.toInt()
        s.mode = ToolMode.PEN
        assertEquals(0xFF111111.toInt(), s.colorArgb)
    }

    @Test
    fun brushSurvivesRestart() {
        val store = FakeStore()
        val s1 = ToolState(store = store)
        s1.colorArgb = 0xFF123456.toInt()
        s1.width = 7f
        s1.mode = ToolMode.ERASER
        s1.width = 22f
        val s2 = ToolState(store = store)
        assertEquals(0xFF123456.toInt(), s2.colorArgb)
        assertEquals(7f, s2.width)
        s2.mode = ToolMode.ERASER
        assertEquals(22f, s2.width)
    }

    @Test
    fun favoritesSurviveRestart() {
        val store = FakeStore()
        ToolState(store = store).addFavorite(0xFF010203.toInt())
        assertTrue(0xFF010203.toInt() in ToolState(store = store).favorites)
    }

    @Test
    fun corruptStoredValuesFallBackToDefaults() {
        val store = FakeStore()
        store.putString("pen_width", "abc")
        store.putString("favorites", "x,y")
        val s = ToolState(store = store)
        assertEquals(4f, s.width)
        assertEquals(ToolState.DEFAULT_FAVORITES, s.favorites)
    }
}
