package com.termux

import com.termux.ui.attach.PathEscape
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeNameTest {
    @Test
    fun removesSpacesAndPreservesExtension() {
        val out = PathEscape.safeName("Ảnh màn hình 2026 (1).png")
        assertFalse(out.contains(' '))
        assertTrue(out.endsWith(".png"))
        assertTrue(out.matches(Regex("[A-Za-z0-9._-]+")))
    }

    @Test
    fun capsLengthAt64Chars() {
        val longName = "very_long_file_name_".repeat(6) + ".json"
        val out = PathEscape.safeName(longName)
        assertTrue(out.length <= 64)
        assertTrue(out.endsWith(".json"))
    }

    @Test
    fun handlesBlankOrSymbolOnlyNames() {
        val out = PathEscape.safeName("   ///   ", fallbackPrefix = "image")
        assertTrue(out.isNotEmpty())
        assertFalse(out.contains(' '))
    }
}
