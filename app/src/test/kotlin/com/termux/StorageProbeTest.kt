package com.termux

import com.termux.state.Agent
import com.termux.state.StorageProbe
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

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
        assertTrue(StorageProbe.installCommand(Agent.OpenCode).isNotBlank())
        assertTrue(StorageProbe.installCommand(Agent.ClaudeCode).isNotBlank())
        assertTrue(StorageProbe.installCommand(Agent.Agy).isNotBlank())
    }
}
