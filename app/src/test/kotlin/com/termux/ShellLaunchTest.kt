package com.termux

import com.termux.state.Agent
import com.termux.state.GlassMode
import com.termux.state.GlassSettingsStore
import com.termux.state.PtySpawner
import com.termux.state.SessionRestore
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
}
