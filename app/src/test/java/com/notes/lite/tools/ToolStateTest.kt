package com.notes.lite.tools

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolStateTest {
    @Test
    fun favoritesCappedAtFive() {
        val s = ToolState()
        for (i in 1..7) s.addFavorite(0xFF000000.toInt() + i)
        assertEquals(5, s.favorites.size)
        assertEquals(0xFF000000.toInt() + 7, s.favorites.last())
    }

    @Test
    fun addingExistingFavoriteDoesNotDuplicate() {
        val s = ToolState(listOf(1, 2, 3))
        s.addFavorite(2)
        assertEquals(listOf(1, 2, 3), s.favorites)
    }

    @Test
    fun nextFavoriteWrapsAround() {
        val s = ToolState(listOf(1, 2, 3))
        s.colorArgb = 3
        s.nextFavorite()
        assertEquals(1, s.colorArgb)
    }

    @Test
    fun nextFavoriteFromUnlistedColorGoesToFirst() {
        val s = ToolState(listOf(10, 20))
        s.colorArgb = 99
        s.nextFavorite()
        assertEquals(10, s.colorArgb)
    }

    @Test
    fun nextFavoriteWithNoFavoritesKeepsColor() {
        val s = ToolState(emptyList())
        s.colorArgb = 5
        s.nextFavorite()
        assertEquals(5, s.colorArgb)
    }
}
