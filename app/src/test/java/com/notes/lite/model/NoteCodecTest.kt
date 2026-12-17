package com.notes.lite.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NoteCodecTest {
    private val sample = Note(
        title = "Maths",
        pageStyle = PageStyle.GRID,
        strokes = listOf(
            Stroke(0xFF112233.toInt(), 3.5f, listOf(Point(1f, 2f, 0.5f), Point(3.25f, 4.75f, 0.9f))),
            Stroke(0xFFFF0000.toInt(), 1f, listOf(Point(10f, 20f, 0.1f)))
        )
    )

    @Test
    fun roundTripPreservesStrokes() {
        assertEquals(sample, NoteCodec.decode(NoteCodec.encode(sample)))
    }

    @Test
    fun emptyNoteRoundTrips() {
        val empty = Note("Blank", PageStyle.BLANK, emptyList())
        assertEquals(empty, NoteCodec.decode(NoteCodec.encode(empty)))
    }

    @Test
    fun rejectsWrongMagic() {
        val bytes = NoteCodec.encode(sample).also { it[0] = 'X'.code.toByte() }
        assertThrows(IllegalArgumentException::class.java) { NoteCodec.decode(bytes) }
    }

    @Test
    fun truncatedFileThrowsNotCrashes() {
        val bytes = NoteCodec.encode(sample)
        val cut = bytes.copyOf(bytes.size / 2)
        assertThrows(IllegalArgumentException::class.java) { NoteCodec.decode(cut) }
    }

    @Test
    fun emojiAndEmptyTitleRoundTrip() {
        val emoji = Note("📝 notes ✏️", PageStyle.LINED, emptyList())
        val noTitle = Note("", PageStyle.LINED, emptyList())
        assertEquals(emoji, NoteCodec.decode(NoteCodec.encode(emoji)))
        assertEquals(noTitle, NoteCodec.decode(NoteCodec.encode(noTitle)))
    }
}
