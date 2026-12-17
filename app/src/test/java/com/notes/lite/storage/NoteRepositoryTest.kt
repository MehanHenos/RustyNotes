package com.notes.lite.storage

import com.notes.lite.model.Note
import com.notes.lite.model.PageStyle
import com.notes.lite.model.Point
import com.notes.lite.model.Stroke
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NoteRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun repo() = NoteRepository(File(tmp.root, "notes"))
    private fun noteWith(title: String, tag: Int) = Note(
        title, PageStyle.GRID, listOf(Stroke(tag, 2f, listOf(Point(tag.toFloat(), 1f, 0.5f))))
    )

    @Test
    fun saveThenLoad() {
        val r = repo()
        val id = r.createNote("Math", "Algebra")
        val note = noteWith("Algebra", 1)
        r.save(id, note)
        assertEquals(note, r.load(id))
    }

    @Test
    fun newNoteStartsEmptyWithItsTitle() {
        val r = repo()
        val id = r.createNote("Math", "Algebra", PageStyle.LINED)
        assertEquals(Note("Algebra", PageStyle.LINED, emptyList()), r.load(id))
    }

    @Test
    fun crashDuringSaveKeepsOldFile() {
        val r = repo()
        val id = r.createNote("Math", "Algebra")
        val old = noteWith("Algebra", 1)
        r.save(id, old)
        File(r.fileOf(id).parentFile, r.fileOf(id).name + ".tmp").writeBytes(byteArrayOf(1, 2, 3))
        assertEquals(old, r.load(id))
        assertEquals(listOf(id), r.listNotes("Math"))
        val newer = noteWith("Algebra", 2)
        r.save(id, newer)
        assertEquals(newer, r.load(id))
    }

    @Test
    fun slashesInTitleAreSafe() {
        val r = repo()
        val id = r.createNote("Folder", "a/b\\c:d")
        r.save(id, noteWith("a/b\\c:d", 3))
        assertEquals("Folder", r.fileOf(id).parentFile!!.name)
        assertEquals(listOf("Folder"), r.listFolders())
        assertEquals("a/b\\c:d", r.load(id).title)
    }

    @Test
    fun pathTraversalInFolderIsBlocked() {
        val r = repo()
        val id = r.createNote("../evil", "x")
        val root = File(tmp.root, "notes").canonicalFile
        assertTrue(r.fileOf(id).canonicalPath.startsWith(root.path + File.separator))
        assertFalse(File(tmp.root, "evil").exists())
    }

    @Test
    fun emptyTitleBecomesUntitled() {
        val r = repo()
        val id = r.createNote("General", "")
        assertTrue(r.fileOf(id).exists())
        assertEquals(listOf(id), r.search("untitled"))
    }

    @Test
    fun duplicateTitlesGetDistinctFiles() {
        val r = repo()
        val a = r.createNote("Math", "Algebra")
        val b = r.createNote("Math", "Algebra")
        assertNotEquals(a, b)
        r.save(a, noteWith("Algebra", 1))
        r.save(b, noteWith("Algebra", 2))
        assertEquals(1f, r.load(a).strokes[0].points[0].x)
        assertEquals(2f, r.load(b).strokes[0].points[0].x)
    }

    @Test
    fun searchIsCaseInsensitive() {
        val r = repo()
        val physics = r.createNote("Science", "Physics")
        r.createNote("Science", "Chemistry")
        assertEquals(listOf(physics), r.search("phys"))
        assertEquals(listOf(physics), r.search("PHYS"))
        assertTrue(r.search("zzz").isEmpty())
    }

    @Test
    fun lastOpenedPersists() {
        val r = repo()
        assertNull(r.lastOpened())
        val id = r.createNote("Math", "Algebra")
        r.markOpened(id)
        assertEquals(id, NoteRepository(File(tmp.root, "notes")).lastOpened())
    }

    @Test
    fun lastOpenedIsNullWhenThatNoteWasDeleted() {
        val r = repo()
        val id = r.createNote("Math", "Algebra")
        r.markOpened(id)
        r.fileOf(id).delete()
        assertNull(r.lastOpened())
    }

    @Test
    fun foldersAreListedSortedEvenWhenEmpty() {
        val r = repo()
        r.createFolder("Zoology")
        r.createFolder("Art")
        assertEquals(listOf("Art", "Zoology"), r.listFolders())
    }

    @Test
    fun corruptNoteFailsWithIllegalArgument() {
        val r = repo()
        val id = r.createNote("Math", "Bad")
        r.fileOf(id).writeBytes(byteArrayOf(9, 9, 9, 9, 9))
        assertThrows(IllegalArgumentException::class.java) { r.load(id) }
    }
}
