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
            File("$homeDirPath/bin", command),
            File(prefixBinPath, command)
        )
        return candidates.firstOrNull { it.isFile && it.canExecute() }
    }

    private const val CLAUDE_CODE_VERSION = "2.1.337"
    private const val CLAUDE_NATIVE_URL =
        "https://registry.npmjs.org/@anthropic-ai/claude-code-linux-arm64/-/" +
            "claude-code-linux-arm64-" + CLAUDE_CODE_VERSION + ".tgz"
    private const val CLAUDE_LAUNCHER =
        "rm -f \"\$PREFIX/bin/claude\" && printf " +
            "'#!/bin/sh\\nexec \"\$PREFIX/bin/glibc-runner\" " +
            "\"\$PREFIX/libexec/claude/claude\" \"\$@\"\\n' > \"\$PREFIX/bin/claude\" && " +
            "chmod 755 \"\$PREFIX/bin/claude\""

    fun installCommand(agent: Agent): String {
        val mirror = "ln -sf \"\$PREFIX/etc/termux/mirrors/default\" \"\$PREFIX/etc/termux/chosen_mirrors\" && " +
            "printf 'deb https://packages-cf.termux.dev/apt/termux-main stable main\\n' > \"\$PREFIX/etc/apt/sources.list\""
        val upgrade = "apt update && apt full-upgrade -y " +
            "-o Dpkg::Options::=\"--force-confdef\" -o Dpkg::Options::=\"--force-confold\""
        return when (agent) {
            Agent.OpenCode -> listOf(
                mirror,
                upgrade,
                "apt install -y curl glibc-repo",
                "apt update",
                "apt install -y glibc",
                "curl -fsSL https://raw.githubusercontent.com/rexroze/opencode-native-termux/main/install.sh | " +
                    "OPENCODE_VERSION=v1.19.6 OPENCODE_TERMUX_INSTALL_DIR=\"\$PREFIX/bin\" OPENCODE_TERMUX_NO_PATH=1 sh"
            ).joinToString(" && ")
            Agent.ClaudeCode -> listOf(
                mirror,
                upgrade,
                "apt install -y curl glibc-repo",
                "apt update",
                "apt install -y glibc glibc-runner",
                "mkdir -p \"\$PREFIX/libexec/claude\"",
                "curl -fsSL $CLAUDE_NATIVE_URL | tar -xz " +
                    "-C \"\$PREFIX/libexec/claude\" --strip-components=1",
                "chmod 755 \"\$PREFIX/libexec/claude/claude\"",
                CLAUDE_LAUNCHER
            ).joinToString(" && ")
            Agent.Agy -> "$mirror && $upgrade && apt install -y curl && curl -fsSL https://antigravity.google/cli/install.sh | bash"
            Agent.Codex -> "$mirror && $upgrade && apt install -y codex"
            Agent.Shell -> ""
        }
    }
}
