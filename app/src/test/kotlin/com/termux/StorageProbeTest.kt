package com.termux

import com.termux.state.Agent
import com.termux.state.AgentShellEnvironment
import com.termux.state.PtySpawner
import com.termux.state.StorageProbe
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StorageProbeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun detectsExternalStoragePaths() {
        assertTrue(StorageProbe.requiresExternalStorageAccess("/sdcard/Documents/AntigravityX/workspaces"))
        assertTrue(StorageProbe.requiresExternalStorageAccess("/storage/emulated/0/Work"))
        assertFalse(StorageProbe.requiresExternalStorageAccess("/data/data/com.aiterm/files/home"))
    }

    @Test
    fun probesRealWriteAccessWithTempFile() {
        val dir = tempFolder.newFolder("workspace")
        assertTrue(StorageProbe.canWriteWorkspace(dir.absolutePath))
        assertTrue(dir.listFiles()?.isEmpty() == true)

        val blockingFile = tempFolder.newFile("not_a_dir")
        assertFalse(StorageProbe.canWriteWorkspace(blockingFile.absolutePath))
    }

    @Test
    fun providesInstallCommandsForAllAgents() {
        val openCodeCmd = StorageProbe.installCommand(Agent.OpenCode)
        assertTrue(openCodeCmd.contains("glibc-repo"))
        assertTrue(openCodeCmd.contains("OPENCODE_VERSION=v1.19.6"))
        val claudeCmd = StorageProbe.installCommand(Agent.ClaudeCode)
        assertTrue(claudeCmd.contains("claude-code-linux-arm64-2.1.337.tgz"))
        assertTrue(claudeCmd.contains("glibc-runner"))
        assertTrue(claudeCmd.contains("chmod 755 \"\$PREFIX/bin/claude\""))
        assertTrue(StorageProbe.installCommand(Agent.Agy).contains("antigravity.google/cli/install.sh"))
        assertTrue(StorageProbe.installCommand(Agent.Codex).contains("apt install -y codex"))
    }

    @Test
    fun launchScriptFallsBackToBashOnNonZeroExit() {
        assertTrue(PtySpawner.buildLaunchScript("/tmp", "opencode", agentMissing = true) == "exec bash -l")
        val script = PtySpawner.buildLaunchScript("/sdcard/work", "opencode", agentMissing = false)
        assertTrue(script.contains("exec bash -l"))
        assertTrue(script.contains("opencode"))
    }

    @Test
    fun findsAgentBinaryInHomeBin() {
        val home = tempFolder.newFolder("home")
        val prefixBin = tempFolder.newFolder("prefix_bin")
        val homeBin = File(home, "bin").apply { mkdirs() }
        val bin = File(homeBin, "opencode").apply {
            writeText("#!/bin/sh\n")
            setExecutable(true)
        }
        assertTrue(StorageProbe.findAgentBinary(prefixBin.absolutePath, home.absolutePath, "opencode") == bin)
    }

    @Test
    fun resolvesTermuxExecLdPreloadLibrary() {
        val libDir = tempFolder.newFolder("lib")
        assertTrue(AgentShellEnvironment.resolveLdPreload(libDir.absolutePath) == null)
        val legacy = File(libDir, "libtermux-exec.so").apply { writeText("elf") }
        assertTrue(AgentShellEnvironment.resolveLdPreload(libDir.absolutePath) == legacy.absolutePath)
        val primary = File(libDir, "libtermux-exec-ld-preload.so").apply { writeText("elf") }
        assertTrue(AgentShellEnvironment.resolveLdPreload(libDir.absolutePath) == primary.absolutePath)
    }
}
