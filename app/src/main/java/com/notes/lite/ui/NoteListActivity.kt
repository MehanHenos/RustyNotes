package com.notes.lite.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import com.notes.lite.MainActivity
import com.notes.lite.storage.NoteId
import com.notes.lite.storage.NoteRepository
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Folders, notes inside a folder, and title search. */
class NoteListActivity : Activity() {
    private lateinit var repo: NoteRepository
    private lateinit var search: EditText
    private lateinit var list: ListView
    private var folder: String? = null
    private var actions: List<() -> Unit> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = NoteRepository(File(filesDir, "notes"))
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bar.addView(Button(this).apply {
            text = "New note"
            isAllCaps = false
            setOnClickListener { newNote() }
        })
        bar.addView(Button(this).apply {
            text = "New folder"
            isAllCaps = false
            setOnClickListener { newFolder() }
        })
        search = EditText(this).apply {
            hint = "Search titles"
            isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) = refresh()
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        list = ListView(this)
        list.setOnItemClickListener { _, _, position, _ -> actions.getOrNull(position)?.invoke() }
        root.addView(bar)
        root.addView(search)
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        val labels = ArrayList<String>()
        val acts = ArrayList<() -> Unit>()
        val query = search.text.toString().trim()
        val current = folder
        when {
            query.isNotEmpty() -> repo.search(query).forEach { id ->
                labels.add("${repo.folderOf(id)} / ${repo.titleOf(id)}")
                acts.add { open(id) }
            }
            current == null -> repo.listFolders().forEach { name ->
                labels.add("Folder: $name")
                acts.add { folder = name; refresh() }
            }
            else -> {
                labels.add("< All folders")
                acts.add { folder = null; refresh() }
                repo.listNotes(current).forEach { id ->
                    labels.add(repo.titleOf(id))
                    acts.add { open(id) }
                }
            }
        }
        actions = acts
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
    }

    private fun open(id: NoteId) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_NOTE, id.path)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }

    private fun newNote() {
        val title = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        open(repo.createNote(folder ?: "General", title))
    }

    private fun newFolder() {
        val input = EditText(this).apply { hint = "Folder name"; isSingleLine = true }
        AlertDialog.Builder(this)
            .setTitle("New folder")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                repo.createFolder(input.text.toString())
                folder = null
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
