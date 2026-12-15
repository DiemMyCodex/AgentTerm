package com.termux.state

import com.termux.app.TermuxService
import com.termux.terminal.TerminalSession
import java.io.File
import java.util.UUID

/**
 * Pure session-restore and naming helpers for SessionViewModel.
 */
object SessionRestore {
    fun formatMetrics(sessions: List<SessionUi>): String? {
        if (sessions.isEmpty()) return null
        val alive = sessions.count { it.pty is PtyState.Alive || it.pty is PtyState.Starting }
        return if (alive == sessions.size) "$alive PTY" else "$alive/${sessions.size} PTY"
    }

    fun projectLabel(workingDir: String, homePath: String): String =
        if (workingDir == homePath) "~" else File(workingDir).name.ifEmpty { workingDir }

    fun inferAgent(shellName: String?): Agent {
        val prefix = shellName.orEmpty().substringBefore(':')
        return Agent.entries.firstOrNull { it.command == prefix } ?: Agent.Shell
    }

    fun syncFromService(
        service: TermuxService,
        homePath: String,
        bindings: MutableMap<String, TerminalSession>
    ): List<SessionUi> {
        val restored = mutableListOf<SessionUi>()
        for (termuxSession in service.termuxSessions) {
            val ts = termuxSession.terminalSession
            if (bindings.values.any { it === ts }) continue
            val cmd = termuxSession.executionCommand
            val id = cmd.shellName?.substringAfter(':', "")?.takeIf { it.isNotEmpty() }
                ?: UUID.randomUUID().toString()
            val cwd = cmd.workingDirectory?.takeIf { it.isNotEmpty() } ?: homePath
            val agent = inferAgent(cmd.shellName)
            val pty = if (ts.isRunning) PtyState.Alive else PtyState.Exited(ts.exitStatus)
            bindings[id] = ts
            restored += SessionUi(
                id = id,
                agent = agent,
                projectName = projectLabel(cwd, homePath),
                workingDir = cwd,
                pty = pty
            )
        }
        return restored
    }
}
