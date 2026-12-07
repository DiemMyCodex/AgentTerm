package com.termux.state

import java.io.File
import java.io.IOException

object StorageProbe {
    fun requiresExternalStorageAccess(path: String): Boolean {
        val clean = path.trim()
        return clean.startsWith("/sdcard") ||
            clean.startsWith("/storage/emulated") ||
            clean.startsWith("/storage/self")
    }

    /**
     * Verifies real write access by creating and deleting a temporary probe file
     * inside [targetPath], rather than trusting permission state alone.
     */
    fun canWriteWorkspace(targetPath: String): Boolean {
        val dir = File(targetPath)
        return try {
            if (!dir.exists() && !dir.mkdirs()) {
                return false
            }
            if (!dir.isDirectory) return false
            val probe = File(dir, ".agentterm_write_probe_${System.nanoTime()}")
            if (!probe.createNewFile()) return false
            probe.delete()
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    fun findAgentBinary(prefixBinPath: String, homeDirPath: String, command: String): File? {
        val candidates = listOf(
            File("$homeDirPath/.local/bin", command),
            File(prefixBinPath, command)
        )
        return candidates.firstOrNull { it.isFile && it.canExecute() }
    }

    fun installCommand(agent: Agent): String = when (agent) {
        Agent.OpenCode -> "pkg upgrade -y && pkg install -y nodejs && npm install -g opencode-ai"
        Agent.ClaudeCode -> "pkg upgrade -y && pkg install -y nodejs && npm install -g @anthropic-ai/claude-code"
        Agent.Agy -> "pkg upgrade -y && pkg install -y nodejs && npm install -g @google/antigravity-cli"
    }
}
