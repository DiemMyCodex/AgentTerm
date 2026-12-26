package com.termux.state

import androidx.compose.runtime.Immutable

enum class Agent(val command: String, val labelResName: String) {
    OpenCode("opencode", "agent_opencode"),
    ClaudeCode("claude", "agent_claude_code"),
    Agy("agy", "agent_agy"),
    Codex("codex", "agent_codex"),
    Shell("bash", "agent_shell")
}

sealed interface PtyState {
    data object Starting : PtyState
    data object Alive : PtyState
    data class Exited(val code: Int) : PtyState
    data class SpawnFailed(val reason: String) : PtyState
}

sealed interface BannerState {
    @Immutable
    data class StorageNeeded(val targetDir: String) : BannerState

    @Immutable
    data class AgentMissing(val agent: Agent, val installCommand: String) : BannerState

    data object BatteryUnrestrictedNeeded : BannerState
}

enum class AttachKind { Image, File }

sealed interface AttachmentUi {
    val id: String
    val displayName: String

    @Immutable
    data class Copying(
        override val id: String,
        override val displayName: String,
        val progress: Float,
        val kind: AttachKind
    ) : AttachmentUi

    @Immutable
    data class Ready(
        override val id: String,
        override val displayName: String,
        val path: String,
        val bytes: Long,
        val kind: AttachKind
    ) : AttachmentUi

    @Immutable
    data class Failed(
        override val id: String,
        override val displayName: String,
        val reason: String,
        val sourceUri: String,
        val kind: AttachKind
    ) : AttachmentUi
}

sealed interface SheetState {
    data object Launcher : SheetState
    data object Vault : SheetState
    data object Settings : SheetState
    data object SessionSwitcher : SheetState
    data class Preview(val id: String) : SheetState
}

@Immutable
data class SessionUi(
    val id: String,
    val agent: Agent,
    val projectName: String,
    val workingDir: String,
    val pty: PtyState,
    val attachments: List<AttachmentUi> = emptyList(),
    val missingAgentCommand: String? = null,
    val customTitle: String? = null
) {
    fun displayTitle(defaultLabel: String): String =
        customTitle?.takeIf { it.isNotBlank() } ?: defaultLabel
}

@Immutable
data class VaultProfileUi(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val maskedKey: String
)

sealed interface VaultTestStatus {
    data object Idle : VaultTestStatus
    data object Testing : VaultTestStatus
    data class Ok(val latencyMs: Long) : VaultTestStatus
    data class HttpError(val code: Int) : VaultTestStatus
    data class Error(val reason: String) : VaultTestStatus
}

@Immutable
data class VaultScreenState(
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val profiles: List<VaultProfileUi> = emptyList(),
    val testStatusById: Map<String, VaultTestStatus> = emptyMap()
)

@Immutable
data class AppUiState(
    val sessions: List<SessionUi> = emptyList(),
    val activeId: String? = null,
    val sheet: SheetState? = null,
    val banner: BannerState? = null,
    val recentProjects: List<String> = emptyList(),
    val lastAgent: Agent = Agent.OpenCode,
    val lastProfileId: String? = null,
    val homePath: String = "",
    val glassMode: GlassMode = GlassMode.On,
    val accentPreset: AccentPreset = AccentPreset.Cobalt,
    val terminalScheme: TerminalScheme = TerminalScheme.Obsidian,
    val snippets: List<SnippetItem> = SnippetsStore.DEFAULT_SNIPPETS,
    val installedAgents: Map<Agent, Boolean> = emptyMap(),
    val actionTrayOpen: Boolean = false,
    val isPowerSave: Boolean = false,
    val keepAliveEnabled: Boolean = true,
    val wakeLockHeld: Boolean = false,
    val batteryUnrestricted: Boolean = true,
    val fontSizeSp: Int = GlassSettingsStore.DEFAULT_FONT_SP,
    val extraKeysReloadTick: Int = 0,
    val vault: VaultScreenState = VaultScreenState(),
    val hapticEvent: HapticEvent? = null
) {
    val activeSession: SessionUi?
        get() = sessions.firstOrNull { it.id == activeId }

    val metricsText: String?
        get() = SessionRestore.formatMetrics(sessions)

    val effectiveGlassMode: GlassMode
        get() = GlassSettingsStore.resolveEffectiveMode(glassMode, isPowerSave)

    val needsBatteryAttention: Boolean
        get() = keepAliveEnabled && !batteryUnrestricted
}

@Immutable
data class HapticEvent(val id: Long, val isError: Boolean)
