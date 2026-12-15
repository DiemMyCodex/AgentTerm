package com.termux

import com.termux.state.Agent
import com.termux.state.GlassMode
import com.termux.state.GlassSettingsStore
import com.termux.state.PtySpawner
import com.termux.state.PtyState
import com.termux.state.SessionRestore
import com.termux.state.SessionUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ShellLaunchTest {
    private val homeDir = "/data/user/0/com.termux/files/home"

    @Test
    fun shellHasNoMissingAgentBannerAndDefaultsToHome() {
        assertNull(PtySpawner.missingInstallCommand(homeDir, Agent.Shell))

        val script = PtySpawner.buildLaunchScript(
            workingDir = homeDir,
            command = Agent.Shell.command,
            agentMissing = false,
            isShell = true
        )
        assertEquals("cd '$homeDir' && exec bash -l", script)
        assertFalse(script.contains("command -v"))
        assertEquals("~", SessionRestore.projectLabel(homeDir, homeDir))
        assertEquals("my-repo", SessionRestore.projectLabel("$homeDir/my-repo", homeDir))
    }

    @Test
    fun powerSaveForcesGlassOnToReduced() {
        assertEquals(GlassMode.Reduced, GlassSettingsStore.resolveEffectiveMode(GlassMode.On, isPowerSave = true))
        assertEquals(GlassMode.On, GlassSettingsStore.resolveEffectiveMode(GlassMode.On, isPowerSave = false))
        assertEquals(GlassMode.Reduced, GlassSettingsStore.resolveEffectiveMode(GlassMode.Reduced, isPowerSave = false))
        assertEquals(GlassMode.Off, GlassSettingsStore.resolveEffectiveMode(GlassMode.Off, isPowerSave = true))
    }

    @Test
    fun arrowDirectionsEmitStandardAndAppCursorEscapeSequences() {
        assertEquals("\u001b[A", PtySpawner.ArrowDirection.Up.sequence(appCursor = false))
        assertEquals("\u001bOA", PtySpawner.ArrowDirection.Up.sequence(appCursor = true))
        assertEquals("\u001b[B", PtySpawner.ArrowDirection.Down.sequence(appCursor = false))
        assertEquals("\u001bOB", PtySpawner.ArrowDirection.Down.sequence(appCursor = true))
        assertEquals("\u001b[D", PtySpawner.ArrowDirection.Left.sequence(appCursor = false))
        assertEquals("\u001bOD", PtySpawner.ArrowDirection.Left.sequence(appCursor = true))
        assertEquals("\u001b[C", PtySpawner.ArrowDirection.Right.sequence(appCursor = false))
        assertEquals("\u001bOC", PtySpawner.ArrowDirection.Right.sequence(appCursor = true))
    }

    @Test
    fun formatMetricsSummarizesAliveAndTotalSessions() {
        assertNull(SessionRestore.formatMetrics(emptyList()))
        val s1 = SessionUi("1", Agent.OpenCode, "repo", "/sdcard/repo", PtyState.Alive)
        val s2 = SessionUi("2", Agent.Shell, "~", homeDir, PtyState.Exited(0))
        assertEquals("1 PTY", SessionRestore.formatMetrics(listOf(s1)))
        assertEquals("1/2 PTY", SessionRestore.formatMetrics(listOf(s1, s2)))
    }
}
