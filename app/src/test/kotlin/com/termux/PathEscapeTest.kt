package com.termux

import com.termux.ui.attach.PathEscape
import org.junit.Assert.assertEquals
import org.junit.Test

class PathEscapeTest {
    @Test
    fun quotesSpacesAndQuotes() {
        assertEquals("'/tmp/my folder/it'\\''s fine.png'", PathEscape.shellQuote("/tmp/my folder/it's fine.png"))
    }

    @Test
    fun quotesUnicodeAndLongPaths() {
        val longSegment = "a".repeat(120)
        val input = "/sdcard/Tài liệu/$longSegment/test.txt"
        assertEquals("'$input'", PathEscape.shellQuote(input))
    }

    @Test
    fun quotesEmptyString() {
        assertEquals("''", PathEscape.shellQuote(""))
    }
}
