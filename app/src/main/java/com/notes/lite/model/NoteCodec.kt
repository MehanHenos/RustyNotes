package com.notes.lite.model

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException

/**
 * Compact binary note format.
 * "INK1", title (int length + UTF-8), page style (byte), stroke count (int), then per stroke:
 * color (int), width (float), point count (int), points as x, y, pressure floats.
 * Any malformed input throws IllegalArgumentException.
 */
object NoteCodec {
    private val MAGIC = byteArrayOf('I'.code.toByte(), 'N'.code.toByte(), 'K'.code.toByte(), '1'.code.toByte())
    private const val POINT_BYTES = 12
    private const val STROKE_HEADER_BYTES = 12

    fun encode(note: Note): ByteArray {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).use { d ->
            d.write(MAGIC)
            val title = note.title.toByteArray(Charsets.UTF_8)
            d.writeInt(title.size)
            d.write(title)
            d.writeByte(note.pageStyle.ordinal)
            d.writeInt(note.strokes.size)
            for (s in note.strokes) {
                d.writeInt(s.colorArgb)
                d.writeFloat(s.width)
                d.writeInt(s.points.size)
                for (p in s.points) {
                    d.writeFloat(p.x)
                    d.writeFloat(p.y)
                    d.writeFloat(p.pressure)
                }
            }
        }
        return out.toByteArray()
    }

    fun decode(bytes: ByteArray): Note {
        val input = ByteArrayInputStream(bytes)
        val d = DataInputStream(input)
        try {
            val magic = ByteArray(MAGIC.size)
            d.readFully(magic)
            require(magic.contentEquals(MAGIC)) { "Not a note file" }

            val titleLen = d.readInt()
            require(titleLen in 0..input.available()) { "Bad title length" }
            val title = ByteArray(titleLen).also { d.readFully(it) }.toString(Charsets.UTF_8)

            val styleIndex = d.readUnsignedByte()
            val styles = PageStyle.values()
            require(styleIndex < styles.size) { "Bad page style" }

            val strokeCount = d.readInt()
            require(strokeCount in 0..input.available() / STROKE_HEADER_BYTES) { "Bad stroke count" }
            val strokes = ArrayList<Stroke>(strokeCount)
            repeat(strokeCount) {
                val color = d.readInt()
                val width = d.readFloat()
                val pointCount = d.readInt()
                require(pointCount in 0..input.available() / POINT_BYTES) { "Bad point count" }
                val points = ArrayList<Point>(pointCount)
                repeat(pointCount) {
                    points.add(Point(d.readFloat(), d.readFloat(), d.readFloat()))
                }
                strokes.add(Stroke(color, width, points))
            }
            return Note(title, styles[styleIndex], strokes)
        } catch (e: EOFException) {
            throw IllegalArgumentException("Truncated note file", e)
        }
    }
}
