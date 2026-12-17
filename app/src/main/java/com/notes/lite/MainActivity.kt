package com.notes.lite

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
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
import com.notes.lite.storage.newNoteTitle
import com.notes.lite.tools.PrefsStore
import com.notes.lite.tools.ToolMode
import com.notes.lite.tools.ToolState
import com.notes.lite.tools.UndoStack
import com.notes.lite.ui.InkView
import com.notes.lite.ui.NoteListActivity
import com.notes.lite.ui.SettingsActivity
import com.notes.lite.ui.ToolbarView
import com.notes.lite.ui.colorsFor
import com.notes.lite.ui.padForSystemBars
import java.io.File

class MainActivity : Activity() {
    private val undo = UndoStack()
    private val mapper = ButtonMapper()
    private val repo by lazy { NoteRepository(File(filesDir, "notes")) }
    private val autosaver = Autosaver(HandlerScheduler(), onError = { onSaveFailed(it) }) { saveCurrent() }
    private lateinit var tools: ToolState
    private lateinit var settings: PenSettings
    private lateinit var root: LinearLayout
    private lateinit var ink: InkView
    private lateinit var toolbar: ToolbarView

    private var currentId: NoteId? = null
    private var currentTitle = ""
    private var currentStyle = PageStyle.BLANK

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = PenSettings(this)
        tools = ToolState(store = PrefsStore(this))
        ink = InkView(this)
        ink.onStrokeFinished = { undo.add(it); autosaver.onChanged() }
        ink.onStrokeErased = { index, _ -> undo.erase(index); autosaver.onChanged() }
        ink.buttonMapper = mapper
        ink.onButtonAction = ::runAction
        toolbar = ToolbarView(
            this, tools, ::applyTool, ::undoAction, ::redoAction,
            ::openSettings, ::openNoteList, ::newNote, ::cyclePageStyle
        )

        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.padForSystemBars()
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
        val theme = settings.theme
        ink.theme = theme
        toolbar.theme = theme
        root.setBackgroundColor(colorsFor(theme).background)
    }

    /** The Focus Pen sends its buttons as Page Down / Page Up key presses. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!mapper.isPenKey(event.keyCode)) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN) {
            mapper.onKeyDown(event.keyCode, event.repeatCount)?.let { runAction(it) }
        }
        return true
    }

    override fun onPause() {
        super.onPause()
        autosaver.flush()
    }

    private fun openInitialNote(from: Intent?) {
        val requested = from?.getStringExtra(EXTRA_NOTE)?.let { NoteId(it) }
        from?.removeExtra(EXTRA_NOTE)
        openNote(requested ?: repo.lastOpened() ?: createDefaultNote())
    }

    private fun createDefaultNote(): NoteId =
        repo.createNote(currentId?.let { repo.folderOf(it) } ?: "General", newNoteTitle())

    private fun openNote(requested: NoteId) {
        var id = requested
        val note = try {
            repo.load(id)
        } catch (e: Exception) {
            Toast.makeText(this, "Couldn't open that note, starting a new one", Toast.LENGTH_LONG).show()
            id = createDefaultNote()
            repo.load(id)
        }
        currentId = id
        currentTitle = note.title
        currentStyle = note.pageStyle
        undo.load(note.strokes)
        ink.pageStyle = note.pageStyle
        toolbar.pageStyle = note.pageStyle
        ink.strokes = note.strokes
        repo.markOpened(id)
    }

    private fun onSaveFailed(e: Exception) {
        Toast.makeText(this, "Couldn't save your note (${e.message}). Will try again.", Toast.LENGTH_LONG).show()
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

    private fun cyclePageStyle() {
        val styles = PageStyle.values()
        currentStyle = styles[(currentStyle.ordinal + 1) % styles.size]
        ink.pageStyle = currentStyle
        toolbar.pageStyle = currentStyle
        autosaver.onChanged()
    }

    private fun runAction(action: ButtonAction) {
        when (action) {
            ButtonAction.ERASER -> tools.mode = if (tools.mode == ToolMode.ERASER) ToolMode.PEN else ToolMode.ERASER
            ButtonAction.PEN -> tools.mode = ToolMode.PEN
            ButtonAction.UNDO -> undoAction()
            ButtonAction.REDO -> redoAction()
            ButtonAction.NEXT_COLOR -> tools.nextFavorite()
        }
        applyTool()
        toolbar.refresh()
    }

    private fun applyTool() {
        ink.setBrush(tools.penColor, tools.penWidth)
        ink.eraserRadiusPx = tools.eraserWidth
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
