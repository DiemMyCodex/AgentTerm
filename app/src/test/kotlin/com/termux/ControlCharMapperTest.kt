package com.termux

import com.termux.view.ControlCharMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class ControlCharMapperTest {

    @Test
    fun mapsLettersToControlCodes() {
        assertEquals(0x10, ControlCharMapper.applyCtrl('p'.code))
        assertEquals(0x03, ControlCharMapper.applyCtrl('c'.code))
        assertEquals(0x01, ControlCharMapper.applyCtrl('a'.code))
        assertEquals(0x1A, ControlCharMapper.applyCtrl('z'.code))
    }

    @Test
    fun mapsSlashAndDigitAliases() {
        assertEquals(0x1F, ControlCharMapper.applyCtrl('/'.code))
        assertEquals(0x1F, ControlCharMapper.applyCtrl('_'.code))
        assertEquals(0x00, ControlCharMapper.applyCtrl(' '.code))
        assertEquals(0x7F, ControlCharMapper.applyCtrl('8'.code))
    }

    @Test
    fun leavesUnmappedCodePointsUnchanged() {
        assertEquals('!'.code, ControlCharMapper.applyCtrl('!'.code))
        assertEquals('1'.code, ControlCharMapper.applyCtrl('1'.code))
    }
}
