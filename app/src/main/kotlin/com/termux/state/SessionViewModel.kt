package com.termux.state

import android.app.Application
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.termux.app.TermuxService
import com.termux.shared.termux.TermuxConstants
import com.termux.terminal.TerminalSession
import com.termux.ui.attach.AttachInsertFormat
import com.termux.view.TerminalView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.UUID

class SessionViewModel(application: Application) : AndroidViewModel(application) {
    private data class PendingLaunch(val agent: Agent, val workingDir: String, val profile: VaultProfileUi?)

    private val homePath: String = TermuxConstants.TERMUX_HOME_DIR_PATH
    private val defaultProjects = listOf("/sdcard/Documents/AntigravityX/workspaces", homePath)
    private val sessionBindings = mutableMapOf<String, TerminalSession>()
    private val sessionProfiles = mutableMapOf<String, VaultProfileUi?>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val settingsStore = GlassSettingsStore(application)
    private var terminalViewRef: WeakReference<TerminalView>? = null
    private var pendingLaunch: PendingLaunch? = null
    private var termuxService: TermuxService? = null
    private var dismissedBatteryBanner = false

    private val _uiState = MutableStateFlow(settingsStore.buildInitialUiState(defaultProjects, homePath))
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val vaultCoordinator = VaultCoordinator(
        repo = VaultRepository(application), scope = viewModelScope,
        updateVault = { transform -> _uiState.update { it.copy(vault = transform(it.vault)) } }
    )
    private val attachmentCoordinator = AttachmentCoordinator(
        app = application, homePath = homePath, scope = viewModelScope,
        updateSession = ::updateSession, onInsertPath = ::insertPathToPty
    )

    init { attachmentCoordinator.cleanupExpired(); vaultCoordinator.load(); refreshInstalledAgents() }

    private val sessionClient = PtySpawner.createSessionClient(
        context = application, mainHandler = mainHandler,
        viewProvider = { terminalViewRef?.get() },
        activeSessionProvider = { _uiState.value.activeId?.let { sessionBindings[it] } },
        onAlive = ::markAlive, onFinished = ::handleSessionFinished, onHaptic = ::emitHaptic
    )

    private fun handleSessionFinished(finishedSession: TerminalSession) {
        val id = idForSession(finishedSession) ?: return
        val exitCode = finishedSession.exitStatus
        updateSession(id) { it.copy(pty = PtyState.Exited(exitCode)) }
        if (exitCode != 0) emitHaptic(isError = true)
    }

    private val serviceListener = object : TermuxService.SessionEventsListener {
        override fun onSessionListChanged() = Unit
        override fun onCurrentSessionRequested(session: TerminalSession) { idForSession(session)?.let(::selectSession) }
        override fun onWakeLockStateChanged(held: Boolean) { _uiState.update { it.copy(wakeLockHeld = held) } }
    }

    fun bindTerminalView(view: TerminalView) { terminalViewRef = WeakReference(view) }
    fun unbindTerminalView(view: TerminalView) { if (terminalViewRef?.get() === view) terminalViewRef = null }

    fun onServiceBound(service: TermuxService) {
        termuxService = service
        service.setTermuxTerminalSessionClient(sessionClient, serviceListener)
        service.setKeepAliveEnabled(_uiState.value.keepAliveEnabled)
        _uiState.update { it.copy(wakeLockHeld = service.isWakeLockHeld) }
        if (_uiState.value.sessions.isEmpty() && service.termuxSessionsSize > 0) {
            val restored = SessionRestore.syncFromService(service, homePath, sessionBindings)
            if (restored.isNotEmpty()) {
                _uiState.update { it.copy(sessions = restored, activeId = restored.last().id, sheet = null) }
            }
        }
        syncBatteryBanner()
        refreshInstalledAgents()
    }

    fun onServiceUnbound() { termuxService?.unsetTermuxTerminalSessionClient(); termuxService = null }
    fun onBootstrapReady() {
        viewModelScope.launch(Dispatchers.IO) { PrefixRelocator.ensureInstalled() }
        refreshInstalledAgents()
    }

    fun terminalSessionFor(id: String?): TerminalSession? = if (id == null) null else sessionBindings[id]
    fun openLauncher() { refreshInstalledAgents(); _uiState.update { it.copy(sheet = SheetState.Launcher) } }
    fun openSwitcher() = _uiState.update { it.copy(sheet = SheetState.SessionSwitcher) }
    fun openSettings() = _uiState.update { it.copy(sheet = SheetState.Settings) }
    fun openPreview(attachmentId: String) = _uiState.update { it.copy(sheet = SheetState.Preview(attachmentId)) }
    fun dismissSheet() = _uiState.update { it.copy(sheet = null) }
    fun openVault() { _uiState.update { it.copy(sheet = SheetState.Vault) }; vaultCoordinator.load() }
    fun toggleActionTray() = _uiState.update { it.copy(actionTrayOpen = !it.actionTrayOpen) }
    fun dismissBanner() {
        if (_uiState.value.banner is BannerState.BatteryUnrestrictedNeeded) dismissedBatteryBanner = true
        _uiState.update { it.copy(banner = null) }
    }

    fun selectSession(id: String) = _uiState.update { state ->
        val target = state.sessions.firstOrNull { it.id == id } ?: return@update state
        val nextBanner = target.missingAgentCommand?.let { BannerState.AgentMissing(target.agent, it) }
        state.copy(activeId = id, banner = nextBanner)
    }

    fun renameSession(id: String, name: String) =
        updateSession(id) { it.copy(customTitle = name.trim().takeIf { n -> n.isNotEmpty() }) }

    fun duplicateSession(id: String) {
        val src = _uiState.value.sessions.firstOrNull { it.id == id } ?: return
        launchAgent(src.agent, src.workingDir, sessionProfiles[id])
    }

    fun closeAllSessions() {
        _uiState.value.sessions.map { it.id }.forEach(::closeSession)
        _uiState.update { it.copy(actionTrayOpen = false, banner = null) }
    }

    fun addRecentProject(path: String) {
        val next = (listOf(path) + _uiState.value.recentProjects.filterNot { it == path }).take(4)
        settingsStore.saveRecentProjects(next); _uiState.update { it.copy(recentProjects = next) }
    }
    fun refreshInstalledAgents() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(installedAgents = AgentCatalog.probeInstalledAgents(homePath)) }
        }
    }
    fun onStoragePermissionUpdated() {
        val pending = pendingLaunch ?: run {
            val b = _uiState.value.banner
            if (b is BannerState.StorageNeeded && StorageProbe.canWriteWorkspace(b.targetDir)) _uiState.update { it.copy(banner = null) }
            return
        }
        if (StorageProbe.canWriteWorkspace(pending.workingDir)) {
            pendingLaunch = null; _uiState.update { it.copy(banner = null) }
            launchAgent(pending.agent, pending.workingDir, pending.profile)
        }
    }
    fun setGlassMode(mode: GlassMode) { settingsStore.saveGlassMode(mode); _uiState.update { it.copy(glassMode = mode) } }
    fun setAccentPreset(p: AccentPreset) { settingsStore.saveAccentPreset(p); _uiState.update { it.copy(accentPreset = p) } }
    fun setTerminalScheme(s: TerminalScheme) { settingsStore.saveTerminalScheme(s); _uiState.update { it.copy(terminalScheme = s) } }
    fun setKeepAliveEnabled(enabled: Boolean) {
        settingsStore.saveKeepAliveEnabled(enabled); _uiState.update { it.copy(keepAliveEnabled = enabled) }
        termuxService?.setKeepAliveEnabled(enabled); syncBatteryBanner()
    }
    fun refreshBatteryUnrestricted(unrestricted: Boolean) {
        _uiState.update { s ->
            val clear = unrestricted && s.banner is BannerState.BatteryUnrestrictedNeeded
            s.copy(batteryUnrestricted = unrestricted, banner = if (clear) null else s.banner)
        }; syncBatteryBanner()
    }
    fun refreshPowerSave(isPowerSave: Boolean) = _uiState.update {
        if (it.isPowerSave == isPowerSave) it else it.copy(isPowerSave = isPowerSave)
    }
    fun setFontSizeSp(sp: Int) {
        val clamped = sp.coerceIn(GlassSettingsStore.MIN_FONT_SP, GlassSettingsStore.MAX_FONT_SP)
        if (_uiState.value.fontSizeSp != clamped) {
            settingsStore.saveFontSizeSp(clamped)
            _uiState.update { it.copy(fontSizeSp = clamped) }
        }
    }

    fun bumpExtraKeysReload() = _uiState.update { it.copy(extraKeysReloadTick = it.extraKeysReloadTick + 1) }
    fun launchShellQuick() { emitHaptic(isError = false); launchAgent(Agent.Shell, homePath, null) }
    fun quickLaunchAgent(agent: Agent, workingDir: String) = launchAgent(agent, workingDir, null)

    fun launchAgent(agent: Agent, workingDir: String, profile: VaultProfileUi?) {
        val service = termuxService ?: return
        if (!ensureWorkspaceAccess(agent, workingDir, profile)) return
        val id = UUID.randomUUID().toString()
        val projectName = SessionRestore.projectLabel(workingDir, homePath)
        addRecentProject(workingDir)
        settingsStore.saveLastAgent(agent)
        settingsStore.saveLastProfileId(profile?.id)
        sessionProfiles[id] = profile
        val missingCmd = PtySpawner.missingInstallCommand(homePath, agent)
        val banner = missingCmd?.let { BannerState.AgentMissing(agent, it) }
        val sessionUi = SessionUi(id, agent, projectName, workingDir, PtyState.Starting, missingAgentCommand = missingCmd)
        _uiState.update { state ->
            state.copy(
                sessions = state.sessions + sessionUi, activeId = id, lastAgent = agent,
                lastProfileId = profile?.id ?: GlassSettingsStore.PROFILE_NONE, sheet = null, banner = banner
            )
        }
        spawnPty(id, agent, workingDir, profile, service, missingCmd != null)
    }

    fun restartActiveSession() { _uiState.value.activeId?.let(::restartSession) }

    fun restartSession(id: String) {
        val target = _uiState.value.sessions.firstOrNull { it.id == id } ?: return
        val service = termuxService ?: return
        val profile = sessionProfiles[id]
        if (!ensureWorkspaceAccess(target.agent, target.workingDir, profile)) return
        sessionBindings.remove(id)?.let { service.removeTermuxSession(it) }
        val missingCmd = PtySpawner.missingInstallCommand(homePath, target.agent)
        val banner = missingCmd?.let { BannerState.AgentMissing(target.agent, it) }
        updateSession(id) { it.copy(pty = PtyState.Starting, missingAgentCommand = missingCmd) }
        _uiState.update { it.copy(activeId = id, banner = banner) }
        spawnPty(id, target.agent, target.workingDir, profile, service, missingCmd != null)
    }

    private fun ensureWorkspaceAccess(agent: Agent, workingDir: String, profile: VaultProfileUi?): Boolean {
        if (StorageProbe.requiresExternalStorageAccess(workingDir) && !StorageProbe.canWriteWorkspace(workingDir)) {
            pendingLaunch = PendingLaunch(agent, workingDir, profile)
            _uiState.update { it.copy(sheet = null, banner = BannerState.StorageNeeded(workingDir)) }
            emitHaptic(isError = true); return false
        }
        pendingLaunch = null; return true
    }

    fun closeSession(id: String) {
        sessionProfiles.remove(id)
        sessionBindings.remove(id)?.let { termuxService?.removeTermuxSession(it) }
        attachmentCoordinator.cleanupSession(id)
        _uiState.update { state ->
            val remaining = state.sessions.filterNot { it.id == id }
            val nextActive = if (state.activeId == id) remaining.lastOrNull()?.id else state.activeId
            state.copy(sessions = remaining, activeId = nextActive, banner = null,
                actionTrayOpen = if (nextActive == null) false else state.actionTrayOpen)
        }
    }

    fun runInstallCommand(command: String): Boolean {
        val session = _uiState.value.activeId?.let { sessionBindings[it] } ?: return false
        if (!session.isRunning) return false
        session.write("$command\n"); dismissBanner(); emitHaptic(isError = false); return true
    }

    fun runSnippet(item: SnippetItem) {
        val suffix = if (item.autoEnter) "\r" else ""
        sendRaw("${item.command}$suffix")
        emitHaptic(isError = false)
    }
    fun addSnippet(label: String, command: String) {
        val next = _uiState.value.snippets + SnippetItem(UUID.randomUUID().toString(), label, command, true)
        settingsStore.saveSnippets(next); _uiState.update { it.copy(snippets = next) }
    }
    fun deleteSnippet(id: String) {
        val next = _uiState.value.snippets.filterNot { it.id == id }
        settingsStore.saveSnippets(next); _uiState.update { it.copy(snippets = next) }
    }

    fun attachUri(uri: Uri, kind: AttachKind) = _uiState.value.activeSession?.let { attachmentCoordinator.attachUri(it, uri, kind) }
    fun retryAttachment(f: AttachmentUi.Failed) { removeAttachment(f.id); attachUri(Uri.parse(f.sourceUri), f.kind) }
    fun removeAttachment(id: String) = _uiState.value.activeSession?.let { attachmentCoordinator.removeAttachment(it, id) }
    fun sendRaw(bytes: String) { _uiState.value.activeId?.let { sessionBindings[it]?.write(bytes) } }
    fun sendArrow(direction: PtySpawner.ArrowDirection) =
        _uiState.value.activeId?.let { sessionBindings[it] }?.let { PtySpawner.sendArrow(it, direction) }
    fun pasteClipboard() = _uiState.value.activeId?.let { sessionBindings[it] }?.let { PtySpawner.pasteClipboard(getApplication(), it) }
    fun loadVault() = vaultCoordinator.load()
    fun saveVaultProfile(id: String?, name: String, url: String, key: String) = vaultCoordinator.save(id, name, url, key)
    fun deleteVaultProfile(id: String) = vaultCoordinator.delete(id)
    fun testVaultProfile(profile: VaultProfileUi) = vaultCoordinator.test(profile)

    private fun spawnPty(
        id: String, agent: Agent, workingDir: String, profile: VaultProfileUi?, service: TermuxService, missing: Boolean
    ) {
        val created = PtySpawner.spawn(service, id, agent, workingDir, profile, missing)
        if (created == null) {
            updateSession(id) { it.copy(pty = PtyState.SpawnFailed("Unable to start PTY")) }
            emitHaptic(isError = true); return
        }
        sessionBindings[id] = created.terminalSession
        emitHaptic(isError = false); syncBatteryBanner()
        viewModelScope.launch { delay(250L); markAlive(created.terminalSession) }
    }

    private fun markAlive(session: TerminalSession) {
        val id = idForSession(session) ?: return
        updateSession(id) { if (it.pty is PtyState.Starting) it.copy(pty = PtyState.Alive) else it }
    }
    private fun emitHaptic(isError: Boolean) = _uiState.update { it.copy(hapticEvent = HapticEvent(System.nanoTime(), isError)) }
    private fun insertPathToPty(sessionId: String, agent: Agent, path: String) {
        val formatted = AttachInsertFormat.format(agent, path)
        sessionBindings[sessionId]?.let { it.emulator?.paste(formatted) ?: it.write(formatted) }
    }
    private fun updateSession(id: String, transform: (SessionUi) -> SessionUi) =
        _uiState.update { state -> state.copy(sessions = state.sessions.map { if (it.id == id) transform(it) else it }) }
    private fun idForSession(session: TerminalSession): String? = sessionBindings.entries.firstOrNull { it.value === session }?.key
    private fun syncBatteryBanner() {
        val st = _uiState.value
        val show = KeepAlivePolicy.shouldShowBatteryBanner(
            st.keepAliveEnabled, st.sessions.size, st.batteryUnrestricted, dismissedBatteryBanner
        )
        if (show && st.banner == null) _uiState.update { it.copy(banner = BannerState.BatteryUnrestrictedNeeded) }
    }
}
