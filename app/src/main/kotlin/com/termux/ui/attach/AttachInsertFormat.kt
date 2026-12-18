package com.termux.ui.attach

import com.termux.state.Agent

/**
 * Single configurable formatter for inserting attached file paths into an active agent PTY.
 */
object AttachInsertFormat {
    enum class Mode {
        RawPath,
        AgentAware
    }

    var defaultMode: Mode = Mode.RawPath

    fun format(agent: Agent, path: String, mode: Mode = defaultMode): String {
        val cleanPath = path.trim()
        val body = when (mode) {
            Mode.RawPath -> cleanPath
            Mode.AgentAware -> when (agent) {
                Agent.OpenCode -> "@$cleanPath"
                Agent.ClaudeCode, Agent.Agy, Agent.Codex, Agent.Shell -> cleanPath
            }
        }
        return "$body "
    }
}
