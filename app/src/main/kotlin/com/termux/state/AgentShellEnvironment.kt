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
        val extraBins = listOf(
            "${TermuxConstants.TERMUX_HOME_DIR_PATH}/.local/bin",
            "${TermuxConstants.TERMUX_HOME_DIR_PATH}/bin"
        )
        val currentParts = env[ENV_PATH].orEmpty().split(':').filter { it.isNotEmpty() }
        val missing = extraBins.filterNot { it in currentParts }
        if (missing.isNotEmpty()) {
            env[ENV_PATH] = (missing + currentParts).joinToString(":")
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
