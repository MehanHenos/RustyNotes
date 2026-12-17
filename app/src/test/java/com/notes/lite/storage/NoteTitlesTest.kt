package com.notes.lite.storage

import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NoteTitlesTest {
    @Test
    fun titleHasNoCharactersThatFileNamesReplace() {
        val title = newNoteTitle(Date(0L))
        assertFalse(title.any { it in "/\\:*?\"<>|" })
        assertEquals(16, title.length)
    }
}
