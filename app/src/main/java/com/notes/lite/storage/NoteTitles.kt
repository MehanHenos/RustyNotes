package com.notes.lite.storage

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Default title for a new note, e.g. "2026-12-16 19-36". Uses no characters that file names replace. */
fun newNoteTitle(now: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd HH-mm", Locale.US).format(now)
