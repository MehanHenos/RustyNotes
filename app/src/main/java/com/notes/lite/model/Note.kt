package com.notes.lite.model

enum class PageStyle { BLANK, LINED, GRID }

data class Note(val title: String, val pageStyle: PageStyle, val strokes: List<Stroke>)
