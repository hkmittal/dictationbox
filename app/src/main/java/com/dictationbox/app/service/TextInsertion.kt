package com.dictationbox.app.service

/** Result of inserting text into a field: the field's new content and where the cursor goes. */
data class Insertion(val newText: String, val cursor: Int, val inserted: String)

/** Cursor-aware insertion, kept free of Android so it can be unit-tested. */
object TextInsertion {

    /**
     * Inserts [text] into [existing] at the selection [selStart]..[selEnd] (replacing any selected text).
     * An unknown or out-of-range selection appends at the end. A space is added when continuing
     * straight after a non-space character.
     */
    fun insert(existing: String, selStart: Int, selEnd: Int, text: String): Insertion {
        var start = selStart
        var end = selEnd
        if (start < 0 || end < 0 || start > existing.length || end > existing.length) {
            start = existing.length
            end = existing.length
        }
        if (start > end) start = end.also { end = start }

        val before = existing.substring(0, start)
        val after = existing.substring(end)
        val needsSpace = before.isNotEmpty() && !before.last().isWhitespace() &&
            text.isNotEmpty() && !text.first().isWhitespace()
        val inserted = if (needsSpace) " $text" else text
        return Insertion(before + inserted + after, before.length + inserted.length, inserted)
    }
}
