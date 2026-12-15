package com.termux.state

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.termux.app.TermuxService
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession
import com.termux.shared.termux.terminal.TermuxTerminalSessionClientBase
import com.termux.terminal.TerminalSession
import com.termux.ui.attach.PathEscape
import com.termux.view.TerminalView

object PtySpawner {
    fun missingInstallCommand(homePath: String, agent: Agent): String? {
        if (agent == Agent.Shell) return null
        val found = StorageProbe.findAgentBinary(
            TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH,
            homePath,
            agent.command
        )
        return if (found == null) StorageProbe.installCommand(agent) else null
    }

    fun buildLaunchScript(workingDir: String, command: String, agentMissing: Boolean, isShell: Boolean = false): String {
        val qDir = PathEscape.shellQuote(workingDir)
        if (isShell) return "cd $qDir && exec bash -l"
        if (agentMissing) return "exec bash -l"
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
        val script = buildLaunchScript(workingDir, agent.command, agentMissing, isShell = agent == Agent.Shell)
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

    enum class ArrowDirection(val code: Char) {
        Up('A'),
        Down('B'),
        Right('C'),
        Left('D');

        fun sequence(appCursor: Boolean): String = if (appCursor) "\u001bO$code" else "\u001b[$code"
    }

    fun sendArrow(session: TerminalSession, direction: ArrowDirection, ctrl: Boolean = false) {
        val appCursor = session.emulator?.isCursorKeysApplicationMode == true
        val sequence = if (ctrl) "\u001b[1;5${direction.code}" else direction.sequence(appCursor)
        session.write(sequence)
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

    fun createSessionClient(
        context: Context,
        mainHandler: Handler,
        viewProvider: () -> TerminalView?,
        activeSessionProvider: () -> TerminalSession?,
        onAlive: (TerminalSession) -> Unit,
        onFinished: (TerminalSession) -> Unit,
        onHaptic: (Boolean) -> Unit
    ): TermuxTerminalSessionClientBase = object : TermuxTerminalSessionClientBase() {
        override fun onTextChanged(changedSession: TerminalSession) {
            val redraw = Runnable {
                val view = viewProvider()
                if (view != null && view.currentSession === changedSession) view.onScreenUpdated()
            }
            if (Looper.myLooper() == Looper.getMainLooper()) redraw.run() else mainHandler.post(redraw)
            onAlive(changedSession)
        }

        override fun onSessionFinished(finishedSession: TerminalSession) = onFinished(finishedSession)

        override fun onCopyTextToClipboard(session: TerminalSession, text: String?) {
            copyToClipboard(context, text)
            if (!text.isNullOrEmpty()) onHaptic(false)
        }

        override fun onPasteTextFromClipboard(session: TerminalSession?) {
            val target = session ?: activeSessionProvider() ?: return
            pasteClipboard(context, target)
        }
    }
}
