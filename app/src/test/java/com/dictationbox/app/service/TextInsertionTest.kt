package com.dictationbox.app.service

import org.junit.Assert.assertEquals
import org.junit.Test

class TextInsertionTest {

    @Test fun `empty field gets the text and cursor at end`() {
        val r = TextInsertion.insert("", 0, 0, "hello")
        assertEquals("hello", r.newText)
        assertEquals(5, r.cursor)
    }

    @Test fun `inserts at cursor in the middle and keeps existing text`() {
        // "Hello |friend" -> cursor after the space
        val r = TextInsertion.insert("Hello friend", 6, 6, "there ")
        assertEquals("Hello there friend", r.newText)
        assertEquals(12, r.cursor)
    }

    @Test fun `adds a space when continuing right after a word`() {
        val r = TextInsertion.insert("Hello", 5, 5, "world")
        assertEquals("Hello world", r.newText)
        assertEquals(11, r.cursor)
    }

    @Test fun `replaces only the selected text`() {
        val r = TextInsertion.insert("I like cats a lot", 7, 11, "dogs")
        assertEquals("I like dogs a lot", r.newText)
    }

    @Test fun `unknown selection appends at end`() {
        val r = TextInsertion.insert("Hi", -1, -1, "there")
        assertEquals("Hi there", r.newText)
        assertEquals(8, r.cursor)
    }

    @Test fun `reversed selection is handled`() {
        val r = TextInsertion.insert("abc def", 7, 4, "xyz")
        assertEquals("abc xyz", r.newText)
    }

    @Test fun `out of range selection appends at end`() {
        val r = TextInsertion.insert("abc", 10, 10, "d")
        assertEquals("abc d", r.newText)
    }
}
