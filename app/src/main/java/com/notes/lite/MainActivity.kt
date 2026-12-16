package com.notes.lite

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import com.notes.lite.model.Note
import com.notes.lite.model.PageStyle
import com.notes.lite.pen.ButtonAction
import com.notes.lite.pen.ButtonMapper
import com.notes.lite.pen.PenSettings
import com.notes.lite.storage.Autosaver
import com.notes.lite.storage.HandlerScheduler
import com.notes.lite.storage.NoteId
import com.notes.lite.storage.NoteRepository
import com.notes.lite.tools.ToolMode
import com.notes.lite.tools.ToolState
import com.notes.lite.tools.UndoStack
import com.notes.lite.ui.InkView
import com.notes.lite.ui.NoteListActivity
import com.notes.lite.ui.SettingsActivity
import com.notes.lite.ui.ToolbarView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val tools = ToolState()
    private val undo = UndoStack()
    private val mapper = ButtonMapper()
    private val repo by lazy { NoteRepository(File(filesDir, "notes")) }
    private val autosaver = Autosaver(HandlerScheduler()) { saveCurrent() }
    private lateinit var settings: PenSettings
    private lateinit var ink: InkView
    private lateinit var toolbar: ToolbarView

    private var currentId: NoteId? = null
    private var currentTitle = ""
    private var currentStyle = PageStyle.BLANK

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = PenSettings(this)
        ink = InkView(this)
        ink.onStrokeFinished = { undo.add(it); autosaver.onChanged() }
        ink.onStrokeErased = { index, _ -> undo.erase(index); autosaver.onChanged() }
        ink.buttonMapper = mapper
        ink.onButtonAction = ::runAction
        toolbar = ToolbarView(
            this, tools, ::applyTool, ::undoAction, ::redoAction,
            ::openSettings, ::openNoteList, ::newNote
        )

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(toolbar)
        root.addView(ink, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        applyTool()
        openInitialNote(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        autosaver.flush()
        setIntent(intent)
        openInitialNote(intent)
    }

    override fun onResume() {
        super.onResume()
        mapper.primary = settings.primary
        mapper.secondary = settings.secondary
        ink.filter.fingersEnabled = settings.fingersEnabled
    }

    override fun onPause() {
        super.onPause()
        autosaver.flush()
    }

    private fun openInitialNote(from: Intent?) {
        val requested = from?.getStringExtra(EXTRA_NOTE)?.let { NoteId(it) }
        val id = requested ?: repo.lastOpened() ?: createDefaultNote()
        openNote(id)
    }

    private fun createDefaultNote(): NoteId {
        val title = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        return repo.createNote(currentId?.let { repo.folderOf(it) } ?: "General", title)
    }

    private fun openNote(id: NoteId) {
        val note = try {
            repo.load(id)
        } catch (e: Exception) {
            Toast.makeText(this, "Couldn't open that note, starting a new one", Toast.LENGTH_LONG).show()
            val fresh = createDefaultNote()
            currentId = fresh
            repo.load(fresh)
        }
        val finalId = currentId?.takeIf { it != id && note.strokes.isEmpty() && !repo.fileOf(id).isFile } ?: id
        currentId = if (repo.fileOf(id).isFile) id else finalId
        currentTitle = note.title
        currentStyle = note.pageStyle
        undo.load(note.strokes)
        ink.strokes = note.strokes
        currentId?.let { repo.markOpened(it) }
    }

    private fun saveCurrent() {
        val id = currentId ?: return
        repo.save(id, Note(currentTitle, currentStyle, undo.current()))
    }

    private fun newNote() {
        autosaver.flush()
        openNote(createDefaultNote())
    }

    private fun openNoteList() {
        autosaver.flush()
        startActivity(Intent(this, NoteListActivity::class.java))
    }

    private fun runAction(action: ButtonAction) {
        when (action) {
            ButtonAction.ERASER -> tools.mode = if (tools.mode == ToolMode.ERASER) ToolMode.PEN else ToolMode.ERASER
            ButtonAction.PEN -> tools.mode = ToolMode.PEN
            ButtonAction.UNDO -> undoAction()
            ButtonAction.REDO -> redoAction()
            ButtonAction.NEXT_COLOR -> {
                tools.mode = ToolMode.PEN
                tools.nextFavorite()
            }
        }
        applyTool()
        toolbar.refresh()
    }

    private fun applyTool() {
        ink.setBrush(tools.colorArgb, tools.width)
        ink.eraseMode = tools.mode == ToolMode.ERASER
    }

    private fun undoAction() {
        if (undo.undo() != null) {
            ink.strokes = undo.current()
            autosaver.onChanged()
        }
    }

    private fun redoAction() {
        if (undo.redo() != null) {
            ink.strokes = undo.current()
            autosaver.onChanged()
        }
    }

    private fun openSettings() = startActivity(Intent(this, SettingsActivity::class.java))

    companion object {
        const val EXTRA_NOTE = "note"
    }
}
