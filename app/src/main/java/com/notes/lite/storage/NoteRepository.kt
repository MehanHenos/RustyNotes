package com.notes.lite.storage

import com.notes.lite.model.Note
import com.notes.lite.model.NoteCodec
import com.notes.lite.model.PageStyle
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** A note's location inside the notes root: "Folder/Title.ink". */
@JvmInline
value class NoteId(val path: String)

/** Notes as files in folders under [root]. Saves go to a temp file first, then replace the note. */
class NoteRepository(private val root: File) {
    init {
        root.mkdirs()
    }

    fun createFolder(name: String): String {
        val safe = safeName(name, DEFAULT_FOLDER)
        File(root, safe).mkdirs()
        return safe
    }

    fun createNote(folder: String, title: String, pageStyle: PageStyle = PageStyle.BLANK): NoteId {
        val folderName = createFolder(folder)
        val dir = File(root, folderName)
        val base = safeName(title, "Untitled")
        var n = 1
        var file = File(dir, base + EXT)
        while (!file.createNewFile()) {
            n++
            file = File(dir, "$base ($n)$EXT")
        }
        val id = NoteId("$folderName/${file.name}")
        save(id, Note(title, pageStyle, emptyList()))
        return id
    }

    fun fileOf(id: NoteId): File {
        val file = File(root, id.path)
        require(file.canonicalPath.startsWith(root.canonicalPath + File.separator)) { "Note outside notes folder" }
        return file
    }

    fun load(id: NoteId): Note = NoteCodec.decode(fileOf(id).readBytes())

    fun save(id: NoteId, note: Note) {
        val file = fileOf(id)
        val tmp = File(file.parentFile, file.name + ".tmp")
        FileOutputStream(tmp).use { out ->
            out.write(NoteCodec.encode(note))
            out.fd.sync()
        }
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    fun listFolders(): List<String> =
        root.listFiles { f -> f.isDirectory }
            ?.map { it.name }
            ?.sortedWith(String.CASE_INSENSITIVE_ORDER)
            ?: emptyList()

    fun listNotes(folder: String): List<NoteId> {
        val dir = File(root, safeName(folder, DEFAULT_FOLDER))
        return dir.listFiles { f -> f.isFile && f.name.endsWith(EXT) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { NoteId("${dir.name}/${it.name}") }
            ?: emptyList()
    }

    /** Case-insensitive match on note titles (as used in file names). Blank query finds nothing. */
    fun search(titleQuery: String): List<NoteId> {
        val q = titleQuery.trim()
        if (q.isEmpty()) return emptyList()
        return listFolders().flatMap { listNotes(it) }
            .filter { titleOf(it).contains(q, ignoreCase = true) }
    }

    fun folderOf(id: NoteId): String = id.path.substringBefore('/')

    fun titleOf(id: NoteId): String =
        id.path.substringAfterLast('/').removeSuffix(EXT).replace(Regex(" \\(\\d+\\)$"), "")

    fun markOpened(id: NoteId) {
        File(root, LAST_FILE).writeText(id.path)
    }

    fun lastOpened(): NoteId? = runCatching {
        val marker = File(root, LAST_FILE)
        if (!marker.isFile) return null
        val id = NoteId(marker.readText())
        if (fileOf(id).isFile) id else null
    }.getOrNull()

    private fun safeName(raw: String, default: String): String {
        val cleaned = raw
            .map { c -> if (c in "/\\:*?\"<>|" || c.code < 32) '_' else c }
            .joinToString("")
            .trim()
            .trim('.')
            .trim()
        var limited = cleaned.take(MAX_NAME)
        if (limited.isNotEmpty() && limited.last().isHighSurrogate()) limited = limited.dropLast(1)
        return limited.ifBlank { default }
    }

    private companion object {
        const val EXT = ".ink"
        const val LAST_FILE = ".last"
        const val DEFAULT_FOLDER = "General"
        const val MAX_NAME = 80
    }
}
