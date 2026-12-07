package com.termux.state

import com.termux.app.TermuxService
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession
import com.termux.ui.attach.PathEscape

object PtySpawner {
    fun missingInstallCommand(homePath: String, agent: Agent): String? {
        val found = StorageProbe.findAgentBinary(
            TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH,
            homePath,
            agent.command
        )
        return if (found == null) StorageProbe.installCommand(agent) else null
    }

    fun spawn(
        service: TermuxService,
        id: String,
        agent: Agent,
        workingDir: String,
        profile: VaultProfileUi?,
        agentMissing: Boolean
    ): TermuxSession? {
        val bashPath = "${TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH}/bash"
        val script = if (agentMissing) {
            "exec bash -l"
        } else {
            "cd ${PathEscape.shellQuote(workingDir)} && exec ${agent.command}"
        }
        return service.createTermuxSessionWithEnv(
            bashPath,
            arrayOf("-lc", script),
            null,
            workingDir,
            false,
            "${agent.command}:$id",
            AgentShellEnvironment(profile)
        )
    }
}
