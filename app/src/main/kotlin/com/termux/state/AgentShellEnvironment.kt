package com.termux.state

import android.content.Context
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.shell.command.environment.TermuxShellEnvironment
import java.util.HashMap

/**
 * Extends TermuxShellEnvironment to expose $HOME/.local/bin and inject optional
 * Vault profile credentials into spawned agent PTY sessions.
 */
class AgentShellEnvironment(
    private val profile: VaultProfileUi?
) : TermuxShellEnvironment() {

    override fun getEnvironment(currentPackageContext: Context, isFailSafe: Boolean): HashMap<String, String> {
        val env = super.getEnvironment(currentPackageContext, isFailSafe)
        val localBin = "${TermuxConstants.TERMUX_HOME_DIR_PATH}/.local/bin"
        val currentPath = env[ENV_PATH].orEmpty()
        if (!currentPath.contains(localBin)) {
            env[ENV_PATH] = if (currentPath.isEmpty()) localBin else "$localBin:$currentPath"
        }

        if (profile != null) {
            val normalizedBase = profile.baseUrl.trimEnd('/')
            env["OPENAI_API_KEY"] = profile.apiKey
            env["OPENAI_BASE_URL"] = normalizedBase
            env["ANTHROPIC_API_KEY"] = profile.apiKey
            env["ANTHROPIC_BASE_URL"] = normalizedBase
        }
        return env
    }
}
