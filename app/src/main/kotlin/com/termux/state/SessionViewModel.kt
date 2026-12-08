package com.termux.state

import android.app.Application
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.termux.app.TermuxService
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.terminal.TermuxTerminalSessionClientBase
import com.termux.terminal.TerminalSession
import com.termux.ui.attach.AttachInsertFormat
import com.termux.view.TerminalView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    private val sessionBindings = mutableMapOf<String, TerminalSession>()
    private val sessionProfiles = mutableMapOf<String, VaultProfileUi?>()
    private val startupTimeoutJobs = mutableMapOf<String, Job>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val settingsStore = GlassSettingsStore(application)
    private var terminalViewRef: WeakReference<TerminalView>? = null
    private var pendingLaunch: PendingLaunch? = null
    private var termuxService: TermuxService? = null
    private var bootstrapReady = false
    private var dismissedBatteryBanner = false

    private val _uiState = MutableStateFlow(
        AppUiState(
            recentProjects = listOf("/sdcard/Documents/AntigravityX/workspaces", homePath),
            homePath = homePath,
            glassMode = settingsStore.loadGlassMode(),
            isPowerSave = GlassSettingsStore.isPowerSave(application),
            keepAliveEnabled = settingsStore.loadKeepAliveEnabled(),
            batteryUnrestricted = KeepAlivePolicy.isIgnoringBatteryOptimizations(application),
            fontSizeSp = settingsStore.loadFontSizeSp()
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val vaultCoordinator = VaultCoordinator(
        repo = VaultRepository(application),
        scope = viewModelScope,
        updateVault = { transform -> _uiState.update { it.copy(vault = transform(it.vault)) } }
    )
    private val attachmentCoordinator = AttachmentCoordinator(
        app = application, homePath = homePath, scope = viewModelScope,
        updateSession = ::updateSession, onInsertPath = ::insertPathToPty
    )

    init { attachmentCoordinator.cleanupExpired(); vaultCoordinator.load() }

    private val sessionClient = object : TermuxTerminalSessionClientBase() {
        override fun onTextChanged(changedSession: TerminalSession) {
            val redraw = Runnable {
                val view = terminalViewRef?.get()
                if (view != null && view.currentSession === changedSession) {
                    view.onScreenUpdated()
                }
            }
            if (Looper.myLooper() == Looper.getMainLooper()) redraw.run() else mainHandler.post(redraw)
            markAlive(changedSession)
        }

        override fun onSessionFinished(finishedSession: TerminalSession) {
            val id = idForSession(finishedSession) ?: return
            startupTimeoutJobs.remove(id)?.cancel()
            val exitCode = finishedSession.exitStatus
            updateSession(id) { it.copy(pty = PtyState.Exited(exitCode)) }
            if (exitCode != 0) emitHaptic(isError = true)
        }

        override fun onCopyTextToClipboard(session: TerminalSession, text: String?) {
            PtySpawner.copyToClipboard(getApplication(), text)
            if (!text.isNullOrEmpty()) emitHaptic(isError = false)
        }
        override fun onPasteTextFromClipboard(session: TerminalSession?) {
            val target = session ?: _uiState.value.activeId?.let { sessionBindings[it] } ?: return
            PtySpawner.pasteClipboard(getApplication(), target)
        }
    }

    private val serviceListener = object : TermuxService.SessionEventsListener {
        override fun onSessionListChanged() = Unit
        override fun onCurrentSessionRequested(session: TerminalSession) { idForSession(session)?.let { selectSession(it) } }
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
            if (restored.isNotEmpty()) _uiState.update { it.copy(sessions = restored, activeId = restored.last().id, sheet = null) }
        }
        syncBatteryBanner()
        if (bootstrapReady && _uiState.value.sessions.isEmpty()) openLauncher()
    }

    fun onServiceUnbound() { termuxService?.unsetTermuxTerminalSessionClient(); termuxService = null }

    fun onBootstrapReady() {
        bootstrapReady = true
        viewModelScope.launch(Dispatchers.IO) { PrefixRelocator.ensureInstalled() }
        if (termuxService != null && _uiState.value.sessions.isEmpty()) openLauncher()
    }

    fun terminalSessionFor(id: String?): TerminalSession? = if (id == null) null else sessionBindings[id]
    fun openLauncher() = _uiState.update { it.copy(sheet = SheetState.Launcher) }
    fun openPreview(attachmentId: String) = _uiState.update { it.copy(sheet = SheetState.Preview(attachmentId)) }
    fun dismissSheet() = _uiState.update { it.copy(sheet = null) }
    fun dismissBanner() {
        if (_uiState.value.banner is BannerState.BatteryUnrestrictedNeeded) dismissedBatteryBanner = true
        _uiState.update { it.copy(banner = null) }
    }
    fun openVault() { _uiState.update { it.copy(sheet = SheetState.Vault) }; vaultCoordinator.load() }

    fun selectSession(id: String) {
        _uiState.update { state ->
            val target = state.sessions.firstOrNull { it.id == id } ?: return@update state
            val nextBanner = target.missingAgentCommand?.let { BannerState.AgentMissing(target.agent, it) }
            state.copy(activeId = id, banner = nextBanner)
        }
    }

    fun addRecentProject(path: String) = _uiState.update {
        it.copy(recentProjects = (listOf(path) + it.recentProjects.filterNot { p -> p == path }).take(3))
    }

    fun onStoragePermissionUpdated() {
        val pending = pendingLaunch ?: run {
            val activeBanner = _uiState.value.banner
            if (activeBanner is BannerState.StorageNeeded && StorageProbe.canWriteWorkspace(activeBanner.targetDir)) {
                _uiState.update { it.copy(banner = null) }
            }
            return
        }
        if (StorageProbe.canWriteWorkspace(pending.workingDir)) {
            pendingLaunch = null
            _uiState.update { it.copy(banner = null) }
            launchAgent(pending.agent, pending.workingDir, pending.profile)
        }
    }

    fun setGlassMode(mode: GlassMode) { settingsStore.saveGlassMode(mode); _uiState.update { it.copy(glassMode = mode) } }
    fun setKeepAliveEnabled(enabled: Boolean) {
        settingsStore.saveKeepAliveEnabled(enabled); _uiState.update { it.copy(keepAliveEnabled = enabled) }
        termuxService?.setKeepAliveEnabled(enabled); syncBatteryBanner()
    }
    fun refreshBatteryUnrestricted(unrestricted: Boolean) {
        _uiState.update { s ->
            val clear = unrestricted && s.banner is BannerState.BatteryUnrestrictedNeeded
            s.copy(batteryUnrestricted = unrestricted, banner = if (clear) null else s.banner)
        }
        syncBatteryBanner()
    }
    fun refreshPowerSave(isPowerSave: Boolean) =
        _uiState.update { if (it.isPowerSave == isPowerSave) it else it.copy(isPowerSave = isPowerSave) }

    fun setFontSizeSp(sp: Int) {
        val clamped = sp.coerceIn(GlassSettingsStore.MIN_FONT_SP, GlassSettingsStore.MAX_FONT_SP)
        if (_uiState.value.fontSizeSp == clamped) return
        settingsStore.saveFontSizeSp(clamped)
        _uiState.update { it.copy(fontSizeSp = clamped) }
    }

    fun bumpExtraKeysReload() = _uiState.update { it.copy(extraKeysReloadTick = it.extraKeysReloadTick + 1) }
    fun launchShellQuick() { emitHaptic(isError = false); launchAgent(Agent.Shell, homePath, null) }

    fun launchAgent(agent: Agent, workingDir: String, profile: VaultProfileUi?) {
        val service = termuxService ?: return
        if (!ensureWorkspaceAccess(agent, workingDir, profile)) return
        val id = UUID.randomUUID().toString()
        val projectName = SessionRestore.projectLabel(workingDir, homePath)
        addRecentProject(workingDir)
        sessionProfiles[id] = profile
        val missingCmd = missingCommandOrNull(agent)
        val banner = missingCmd?.let { BannerState.AgentMissing(agent, it) }
        val sessionUi = SessionUi(id, agent, projectName, workingDir, PtyState.Starting, missingAgentCommand = missingCmd)
        _uiState.update { state ->
            state.copy(sessions = state.sessions + sessionUi, activeId = id, sheet = null, banner = banner)
        }
        spawnPty(id, agent, workingDir, profile, service, missingCmd != null)
    }

    fun restartActiveSession() {
        val active = _uiState.value.activeSession ?: return
        val service = termuxService ?: return
        val profile = sessionProfiles[active.id]
        if (!ensureWorkspaceAccess(active.agent, active.workingDir, profile)) return
        sessionBindings.remove(active.id)?.let { service.removeTermuxSession(it) }
        val missingCmd = missingCommandOrNull(active.agent)
        val banner = missingCmd?.let { BannerState.AgentMissing(active.agent, it) }
        updateSession(active.id) { it.copy(pty = PtyState.Starting, missingAgentCommand = missingCmd) }
        _uiState.update { it.copy(banner = banner) }
        spawnPty(active.id, active.agent, active.workingDir, profile, service, missingCmd != null)
    }

    private fun ensureWorkspaceAccess(agent: Agent, workingDir: String, profile: VaultProfileUi?): Boolean {
        if (StorageProbe.requiresExternalStorageAccess(workingDir) && !StorageProbe.canWriteWorkspace(workingDir)) {
            pendingLaunch = PendingLaunch(agent, workingDir, profile)
            _uiState.update { it.copy(sheet = null, banner = BannerState.StorageNeeded(workingDir)) }
            emitHaptic(isError = true)
            return false
        }
        pendingLaunch = null
        return true
    }

    fun closeSession(id: String) {
        startupTimeoutJobs.remove(id)?.cancel()
        sessionProfiles.remove(id)
        sessionBindings.remove(id)?.let { termuxService?.removeTermuxSession(it) }
        attachmentCoordinator.cleanupSession(id)
        _uiState.update { state ->
            val remaining = state.sessions.filterNot { it.id == id }
            val nextActive = if (state.activeId == id) remaining.lastOrNull()?.id else state.activeId
            state.copy(sessions = remaining, activeId = nextActive, banner = null)
        }
    }

    fun attachUri(uri: Uri, kind: AttachKind) = _uiState.value.activeSession?.let { attachmentCoordinator.attachUri(it, uri, kind) }
    fun retryAttachment(failed: AttachmentUi.Failed) { removeAttachment(failed.id); attachUri(Uri.parse(failed.sourceUri), failed.kind) }
    fun removeAttachment(id: String) = _uiState.value.activeSession?.let { attachmentCoordinator.removeAttachment(it, id) }
    fun sendRaw(bytes: String) { _uiState.value.activeId?.let { sessionBindings[it]?.write(bytes) } }
    fun sendArrow(direction: PtySpawner.ArrowDirection) =
        _uiState.value.activeId?.let { sessionBindings[it] }?.let { PtySpawner.sendArrow(it, direction) }
    fun pasteClipboard() = _uiState.value.activeId?.let { sessionBindings[it] }?.let { PtySpawner.pasteClipboard(getApplication(), it) }

    fun loadVault() = vaultCoordinator.load()
    fun saveVaultProfile(id: String?, name: String, baseUrl: String, apiKey: String) = vaultCoordinator.save(id, name, baseUrl, apiKey)
    fun deleteVaultProfile(id: String) = vaultCoordinator.delete(id)
    fun testVaultProfile(profile: VaultProfileUi) = vaultCoordinator.test(profile)

    private fun spawnPty(
        id: String, agent: Agent, workingDir: String, profile: VaultProfileUi?, service: TermuxService, agentMissing: Boolean
    ) {
        val created = PtySpawner.spawn(service, id, agent, workingDir, profile, agentMissing)
        if (created == null) {
            updateSession(id) { it.copy(pty = PtyState.SpawnFailed("Unable to start PTY")) }
            emitHaptic(isError = true); return
        }
        sessionBindings[id] = created.terminalSession
        emitHaptic(isError = false)
        syncBatteryBanner()
        startupTimeoutJobs[id]?.cancel()
        startupTimeoutJobs[id] = viewModelScope.launch {
            delay(10_000L)
            if (_uiState.value.sessions.firstOrNull { it.id == id }?.pty is PtyState.Starting) {
                updateSession(id) { it.copy(pty = PtyState.SpawnFailed("Timeout (10s)")) }; emitHaptic(isError = true)
            }
        }
        viewModelScope.launch { delay(250L); markAlive(created.terminalSession) }
    }

    private fun missingCommandOrNull(agent: Agent): String? = PtySpawner.missingInstallCommand(homePath, agent)
    private fun markAlive(session: TerminalSession) {
        val id = idForSession(session) ?: return
        startupTimeoutJobs.remove(id)?.cancel()
        updateSession(id) { if (it.pty is PtyState.Starting) it.copy(pty = PtyState.Alive) else it }
    }
    private fun emitHaptic(isError: Boolean) = _uiState.update { it.copy(hapticEvent = HapticEvent(System.nanoTime(), isError)) }
    private fun insertPathToPty(sessionId: String, agent: Agent, path: String) {
        val formatted = AttachInsertFormat.format(agent, path)
        sessionBindings[sessionId]?.let { it.emulator?.paste(formatted) ?: it.write(formatted) }
    }
    private fun updateSession(id: String, transform: (SessionUi) -> SessionUi) {
        _uiState.update { state -> state.copy(sessions = state.sessions.map { if (it.id == id) transform(it) else it }) }
    }
    private fun idForSession(session: TerminalSession): String? = sessionBindings.entries.firstOrNull { it.value === session }?.key

    private fun syncBatteryBanner() {
        val st = _uiState.value
        val show = KeepAlivePolicy.shouldShowBatteryBanner(
            st.keepAliveEnabled, st.sessions.size, st.batteryUnrestricted, dismissedBatteryBanner
        )
        if (show && st.banner == null) _uiState.update { it.copy(banner = BannerState.BatteryUnrestrictedNeeded) }
    }
}
