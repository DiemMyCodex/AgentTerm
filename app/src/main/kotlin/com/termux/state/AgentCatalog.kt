package com.termux.state

import com.termux.R
import com.termux.shared.termux.TermuxConstants

object AgentCatalog {
    fun probeInstalledAgents(homePath: String): Map<Agent, Boolean> {
        val binDir = TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH
        return Agent.entries.associateWith { agent ->
            if (agent == Agent.Shell) true
            else StorageProbe.findAgentBinary(binDir, homePath, agent.command) != null
        }
    }

    fun installCommandOrNull(agent: Agent): String? =
        if (agent == Agent.Shell) null else StorageProbe.installCommand(agent)

    fun labelRes(agent: Agent): Int = when (agent) {
        Agent.OpenCode -> R.string.agent_opencode
        Agent.ClaudeCode -> R.string.agent_claude_code
        Agent.Agy -> R.string.agent_agy
        Agent.Codex -> R.string.agent_codex
        Agent.Shell -> R.string.agent_shell
    }

    fun shortTag(agent: Agent): String = when (agent) {
        Agent.OpenCode -> "opencode"
        Agent.ClaudeCode -> "claude"
        Agent.Agy -> "agy"
        Agent.Codex -> "codex"
        Agent.Shell -> "bash"
    }

    fun description(agent: Agent): String = when (agent) {
        Agent.OpenCode -> "Open-source coding CLI"
        Agent.ClaudeCode -> "Anthropic agent CLI"
        Agent.Agy -> "Antigravity agent CLI"
        Agent.Codex -> "OpenAI coding CLI"
        Agent.Shell -> "Native Bionic bash"
    }
}
