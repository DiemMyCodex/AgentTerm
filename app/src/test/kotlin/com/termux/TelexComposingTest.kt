package com.termux

import com.termux.view.TerminalComposingTracker
import org.junit.Assert.assertEquals
import org.junit.Test

class TelexComposingTest {

    @Test
    fun telexComposingUpdatesIncrementallyAndCommitsWithoutDuplication() {
        val tracker = TerminalComposingTracker()
        val pty = StringBuilder()

        fun applyUpdate(text: String) {
            val diff = tracker.updateTo(text)
            repeat(diff.deleteCodePoints) { if (pty.isNotEmpty()) pty.deleteCharAt(pty.length - 1) }
            pty.append(diff.appendText)
        }

        applyUpdate("t")
        assertEquals("t", pty.toString())

        applyUpdate("ti")
        assertEquals("ti", pty.toString())

        applyUpdate("tie")
        assertEquals("tie", pty.toString())

        val circumflexDiff = tracker.updateTo("ti\u00ea")
        assertEquals(1, circumflexDiff.deleteCodePoints)
        assertEquals("\u00ea", circumflexDiff.appendText)
        repeat(circumflexDiff.deleteCodePoints) { pty.deleteCharAt(pty.length - 1) }
        pty.append(circumflexDiff.appendText)
        assertEquals("ti\u00ea", pty.toString())

        applyUpdate("ti\u1ebf")
        assertEquals("ti\u1ebf", pty.toString())

        applyUpdate("ti\u1ebfng")
        assertEquals("ti\u1ebfng", pty.toString())

        val commitDiff = tracker.commit("ti\u1ebfng ")
        assertEquals(0, commitDiff.deleteCodePoints)
        assertEquals(" ", commitDiff.appendText)
        pty.append(commitDiff.appendText)
        assertEquals("ti\u1ebfng ", pty.toString())
        assertEquals("", tracker.composingText)
    }

    @Test
    fun finishComposingTextDoesNotDuplicateAlreadyStreamedText() {
        val tracker = TerminalComposingTracker()
        tracker.updateTo("d")
        tracker.updateTo("\u0111")
        tracker.updateTo("\u0111i")

        val finishDiff = tracker.commit("\u0111i")
        assertEquals(0, finishDiff.deleteCodePoints)
        assertEquals("", finishDiff.appendText)
        assertEquals("", tracker.composingText)
    }

    @Test
    fun backspaceMidComposingAndCancelClearCleanly() {
        val tracker = TerminalComposingTracker()
        tracker.updateTo("tr\u01b0\u1eddng")

        val backDiff = tracker.updateTo("tr\u01b0\u1edd")
        assertEquals(2, backDiff.deleteCodePoints)
        assertEquals("", backDiff.appendText)

        val cancelDiff = tracker.commit("")
        assertEquals(4, cancelDiff.deleteCodePoints)
        assertEquals("", cancelDiff.appendText)
    }

    @Test
    fun telexChaofToneRewriteAndSuggestionCommitDoNotDuplicate() {
        val tracker = TerminalComposingTracker()
        val pty = StringBuilder()

        fun applyUpdate(text: String) {
            val diff = tracker.updateTo(text)
            repeat(diff.deleteCodePoints) { if (pty.isNotEmpty()) pty.deleteCharAt(pty.length - 1) }
            pty.append(diff.appendText)
        }

        applyUpdate("c")
        applyUpdate("ch")
        applyUpdate("cha")
        applyUpdate("chao")
        assertEquals("chao", pty.toString())

        applyUpdate("ch\u00e0o")
        assertEquals("ch\u00e0o", pty.toString())

        val suggestionCommit = tracker.commit("ch\u00e0o")
        assertEquals(0, suggestionCommit.deleteCodePoints)
        assertEquals("", suggestionCommit.appendText)
        assertEquals("", tracker.composingText)
        assertEquals("ch\u00e0o", pty.toString())
    }
}
