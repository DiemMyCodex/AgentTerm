package com.termux.state

import android.content.Context
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.shell.command.environment.TermuxShellEnvironment
import java.io.File
import java.util.HashMap

/**
 * Extends TermuxShellEnvironment to expose user bin directories, preload termux-exec,
 * and inject optional Vault profile credentials into spawned agent PTY sessions.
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
        if (!isFailSafe && env["LD_PRELOAD"].isNullOrEmpty()) {
            resolveLdPreload(TermuxConstants.TERMUX_LIB_PREFIX_DIR_PATH)?.let { env["LD_PRELOAD"] = it }
        }

        if (env["LANG"].isNullOrEmpty()) env["LANG"] = "C.UTF-8"
        if (env["TERM"].isNullOrEmpty()) env["TERM"] = "xterm-256color"
        if (env["DISABLE_AUTOUPDATER"].isNullOrEmpty()) env["DISABLE_AUTOUPDATER"] = "1"
        if (profile != null) {
            val normalizedBase = profile.baseUrl.trimEnd('/')
            env["OPENAI_BASE_URL"] = normalizedBase
            env["ANTHROPIC_BASE_URL"] = normalizedBase
            if (profile.apiKey.isNotBlank()) {
                env["OPENAI_API_KEY"] = profile.apiKey
                env["ANTHROPIC_API_KEY"] = profile.apiKey
            }
        }
        return env
    }

    companion object {
        private val PRELOAD_LIBS = listOf("libtermux-exec-ld-preload.so", "libtermux-exec.so")

        fun resolveLdPreload(libDirPath: String): String? =
            PRELOAD_LIBS.map { File(libDirPath, it) }
                .firstOrNull { it.isFile }
                ?.absolutePath
    }
}
