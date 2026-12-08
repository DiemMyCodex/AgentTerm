package com.termux.state

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.termux.app.TermuxService
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession
import com.termux.terminal.TerminalSession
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

    fun buildLaunchScript(workingDir: String, command: String, agentMissing: Boolean): String {
        if (agentMissing) return "exec bash -l"
        val qDir = PathEscape.shellQuote(workingDir)
        return "cd $qDir && $command; st=\$?; " +
            "[ \$st -eq 0 ] || { echo \"AgentTerm: $command exited (\$st) - dropping to bash\"; exec bash -l; }"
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
        val script = buildLaunchScript(workingDir, agent.command, agentMissing)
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

    fun sendArrow(session: TerminalSession, up: Boolean) {
        val appCursor = session.emulator?.isCursorKeysApplicationMode == true
        val seq = when {
            up && appCursor -> "\u001bOA"
            up -> "\u001b[A"
            appCursor -> "\u001bOB"
            else -> "\u001b[B"
        }
        session.write(seq)
    }

    fun pasteClipboard(context: Context, session: TerminalSession) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        if (!text.isNullOrEmpty()) session.emulator?.paste(text) ?: session.write(text)
    }

    fun copyToClipboard(context: Context, text: String?) {
        if (text.isNullOrEmpty()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("terminal", text))
    }
}
