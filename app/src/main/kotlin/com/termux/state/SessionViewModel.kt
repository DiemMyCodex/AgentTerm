package com.termux.state

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.termux.app.TermuxService
import com.termux.shared.termux.TermuxConstants
import com.termux.shared.termux.terminal.TermuxTerminalSessionClientBase
import com.termux.terminal.TerminalSession
import com.termux.ui.attach.AttachInsertFormat
import com.termux.ui.attach.PathEscape
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class SessionViewModel(application: Application) : AndroidViewModel(application) {

    private val vaultRepo = VaultRepository(application)
    private val homePath: String = TermuxConstants.TERMUX_HOME_DIR_PATH
    private val sessionBindings = mutableMapOf<String, TerminalSession>()
    private val sessionProfiles = mutableMapOf<String, VaultProfileUi?>()
    private val startupTimeoutJobs = mutableMapOf<String, Job>()

    private var termuxService: TermuxService? = null
    private var bootstrapReady = false

    private val _uiState = MutableStateFlow(AppUiState(recentProjects = defaultProjects()))
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val attachmentCoordinator = AttachmentCoordinator(
        app = application,
        homePath = homePath,
        scope = viewModelScope,
        updateSession = ::updateSession,
        onInsertPath = ::insertPathToPty
    )

    init {
        attachmentCoordinator.cleanupExpired()
        loadVault()
    }

    private val sessionClient = object : TermuxTerminalSessionClientBase() {
        override fun onTextChanged(changedSession: TerminalSession) = markAlive(changedSession)
        override fun onSessionFinished(finishedSession: TerminalSession) {
            val id = idForSession(finishedSession) ?: return
            startupTimeoutJobs.remove(id)?.cancel()
            updateSession(id) { it.copy(pty = PtyState.Exited(finishedSession.exitStatus)) }
        }
    }

    private val serviceListener = object : TermuxService.SessionEventsListener {
        override fun onSessionListChanged() = Unit
        override fun onCurrentSessionRequested(session: TerminalSession) {
            idForSession(session)?.let { selectSession(it) }
        }
    }

    fun onServiceBound(service: TermuxService) {
        termuxService = service
        service.setTermuxTerminalSessionClient(sessionClient, serviceListener)
        if (bootstrapReady && _uiState.value.sessions.isEmpty()) openLauncher()
    }

    fun onServiceUnbound() {
        termuxService?.unsetTermuxTerminalSessionClient()
        termuxService = null
    }

    fun onBootstrapReady() {
        bootstrapReady = true
        if (termuxService != null && _uiState.value.sessions.isEmpty()) openLauncher()
    }

    fun terminalSessionFor(id: String?): TerminalSession? = if (id == null) null else sessionBindings[id]
    fun openLauncher() = _uiState.update { it.copy(sheet = SheetState.Launcher) }
    fun openPreview(attachmentId: String) = _uiState.update { it.copy(sheet = SheetState.Preview(attachmentId)) }
    fun dismissSheet() = _uiState.update { it.copy(sheet = null) }

    fun openVault() {
        _uiState.update { it.copy(sheet = SheetState.Vault) }
        loadVault()
    }

    fun selectSession(id: String) {
        _uiState.update { state -> if (state.sessions.any { it.id == id }) state.copy(activeId = id) else state }
    }

    fun toggleAttachMode() {
        _uiState.update { state ->
            val next = if (state.attachMode == AttachKind.Image) AttachKind.File else AttachKind.Image
            state.copy(attachMode = next)
        }
    }

    fun addRecentProject(path: String) {
        _uiState.update { state ->
            state.copy(recentProjects = (listOf(path) + state.recentProjects.filterNot { it == path }).take(3))
        }
    }

    fun launchAgent(agent: Agent, workingDir: String, profile: VaultProfileUi?) {
        val service = termuxService ?: return
        val id = UUID.randomUUID().toString()
        val projectName = File(workingDir).name.ifEmpty { workingDir }
        addRecentProject(workingDir)
        sessionProfiles[id] = profile
        val sessionUi = SessionUi(id, agent, projectName, workingDir, PtyState.Starting)
        _uiState.update { state -> state.copy(sessions = state.sessions + sessionUi, activeId = id, sheet = null) }
        spawnPty(id, agent, workingDir, profile, service)
    }

    fun restartActiveSession() {
        val active = _uiState.value.activeSession ?: return
        val service = termuxService ?: return
        sessionBindings.remove(active.id)?.let { service.removeTermuxSession(it) }
        updateSession(active.id) { it.copy(pty = PtyState.Starting) }
        spawnPty(active.id, active.agent, active.workingDir, sessionProfiles[active.id], service)
    }

    fun closeSession(id: String) {
        startupTimeoutJobs.remove(id)?.cancel()
        sessionProfiles.remove(id)
        sessionBindings.remove(id)?.let { termuxService?.removeTermuxSession(it) }
        attachmentCoordinator.cleanupSession(id)
        _uiState.update { state ->
            val remaining = state.sessions.filterNot { it.id == id }
            val nextActive = if (state.activeId == id) remaining.lastOrNull()?.id else state.activeId
            state.copy(sessions = remaining, activeId = nextActive)
        }
    }

    fun attachUri(uri: Uri, kind: AttachKind) {
        val active = _uiState.value.activeSession ?: return
        attachmentCoordinator.attachUri(active, uri, kind)
    }

    fun retryAttachment(failed: AttachmentUi.Failed) {
        removeAttachment(failed.id)
        attachUri(Uri.parse(failed.sourceUri), failed.kind)
    }

    fun removeAttachment(attachmentId: String) {
        val active = _uiState.value.activeSession ?: return
        attachmentCoordinator.removeAttachment(active, attachmentId)
    }

    fun sendRaw(bytes: String) {
        val activeId = _uiState.value.activeId ?: return
        sessionBindings[activeId]?.write(bytes)
    }

    fun sendArrow(up: Boolean) {
        val activeId = _uiState.value.activeId ?: return
        val session = sessionBindings[activeId] ?: return
        val appCursor = session.emulator?.isCursorKeysApplicationMode == true
        val seq = when {
            up && appCursor -> "\u001bOA"
            up -> "\u001b[A"
            appCursor -> "\u001bOB"
            else -> "\u001b[B"
        }
        session.write(seq)
    }

    fun pasteClipboard() {
        val activeId = _uiState.value.activeId ?: return
        val session = sessionBindings[activeId] ?: return
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString()
        if (!text.isNullOrEmpty()) session.emulator?.paste(text) ?: session.write(text)
    }

    fun loadVault() {
        _uiState.update { it.copy(vault = it.vault.copy(isLoading = true, loadError = null)) }
        viewModelScope.launch {
            vaultRepo.loadProfiles()
                .onSuccess { list ->
                    _uiState.update { it.copy(vault = it.vault.copy(isLoading = false, profiles = list)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(vault = it.vault.copy(isLoading = false, loadError = err.message ?: "Load failed"))
                    }
                }
        }
    }

    fun saveVaultProfile(id: String?, name: String, baseUrl: String, apiKey: String) {
        viewModelScope.launch {
            vaultRepo.saveProfile(id, name, baseUrl, apiKey)
                .onSuccess { list -> _uiState.update { it.copy(vault = it.vault.copy(profiles = list)) } }
        }
    }

    fun deleteVaultProfile(id: String) {
        viewModelScope.launch {
            vaultRepo.deleteProfile(id)
                .onSuccess { list -> _uiState.update { it.copy(vault = it.vault.copy(profiles = list)) } }
        }
    }

    fun testVaultProfile(profile: VaultProfileUi) {
        setVaultTestStatus(profile.id, VaultTestStatus.Testing)
        viewModelScope.launch {
            setVaultTestStatus(profile.id, vaultRepo.testEndpoint(profile.baseUrl, profile.apiKey))
        }
    }

    private fun spawnPty(id: String, agent: Agent, workingDir: String, profile: VaultProfileUi?, service: TermuxService) {
        val bashPath = "${TermuxConstants.TERMUX_BIN_PREFIX_DIR_PATH}/bash"
        val cmd = agent.command
        val script = "cd ${PathEscape.shellQuote(workingDir)} 2>/dev/null || true; " +
            "if command -v $cmd >/dev/null 2>&1; then exec $cmd; else echo '$cmd not found in PATH'; exec bash -l; fi"

        val created = service.createTermuxSessionWithEnv(
            bashPath, arrayOf("-lc", script), null, workingDir, false, "${agent.command}:$id", AgentShellEnvironment(profile)
        )
        if (created == null) {
            updateSession(id) { it.copy(pty = PtyState.SpawnFailed("Unable to start PTY")) }
            return
        }
        sessionBindings[id] = created.terminalSession
        startupTimeoutJobs[id]?.cancel()
        startupTimeoutJobs[id] = viewModelScope.launch {
            delay(10_000L)
            if (_uiState.value.sessions.firstOrNull { it.id == id }?.pty is PtyState.Starting) {
                updateSession(id) { it.copy(pty = PtyState.SpawnFailed("Timeout (10s)")) }
            }
        }
        viewModelScope.launch {
            delay(250L)
            markAlive(created.terminalSession)
        }
    }

    private fun markAlive(session: TerminalSession) {
        val id = idForSession(session) ?: return
        startupTimeoutJobs.remove(id)?.cancel()
        updateSession(id) { if (it.pty is PtyState.Starting) it.copy(pty = PtyState.Alive) else it }
    }

    private fun insertPathToPty(sessionId: String, agent: Agent, path: String) {
        val formatted = AttachInsertFormat.format(agent, path)
        val termSession = sessionBindings[sessionId] ?: return
        termSession.emulator?.paste(formatted) ?: termSession.write(formatted)
    }

    private fun updateSession(id: String, transform: (SessionUi) -> SessionUi) {
        _uiState.update { state -> state.copy(sessions = state.sessions.map { if (it.id == id) transform(it) else it }) }
    }

    private fun setVaultTestStatus(profileId: String, status: VaultTestStatus) {
        _uiState.update { state ->
            val updated = state.vault.testStatusById + (profileId to status)
            state.copy(vault = state.vault.copy(testStatusById = updated))
        }
    }

    private fun idForSession(session: TerminalSession): String? =
        sessionBindings.entries.firstOrNull { it.value === session }?.key

    private fun defaultProjects(): List<String> = listOf(
        "/sdcard/Documents/AntigravityX/workspaces",
        homePath
    )
}
