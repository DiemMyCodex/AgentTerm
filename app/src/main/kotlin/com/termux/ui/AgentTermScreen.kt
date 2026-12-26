package com.termux.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.termux.state.Agent
import com.termux.state.AppUiState
import com.termux.state.AttachmentUi
import com.termux.state.GlassMode
import com.termux.state.PtySpawner
import com.termux.state.SheetState
import com.termux.terminal.TerminalSession
import com.termux.ui.actionbar.ActionTray
import com.termux.ui.actionbar.AgentActionBar
import com.termux.ui.actionbar.ShellExtraKeysBar
import com.termux.ui.attach.AttachmentChipRow
import com.termux.ui.sheets.LauncherSheet
import com.termux.ui.sheets.PreviewSheet
import com.termux.ui.sheets.SessionSwitcherSheet
import com.termux.ui.sheets.SettingsSheet
import com.termux.ui.sheets.VaultSheet
import com.termux.ui.terminal.TerminalViewport
import com.termux.ui.terminal.TerminalViewportHolder
import com.termux.ui.terminal.agentBottomInsets
import com.termux.ui.theme.GlassBackdropLayer
import com.termux.ui.theme.GlassThemeState
import com.termux.ui.theme.GlassWindowBlur
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.topbar.TopBar

@Composable
fun AgentTermScreen(
    state: AppUiState,
    terminalSession: TerminalSession?,
    cb: AgentTermCallbacks
) {
    val activeSession = state.activeSession
    val viewportHolder = remember { TerminalViewportHolder() }
    val rootView = LocalView.current
    val context = LocalContext.current
    val effectiveGlass = state.effectiveGlassMode
    val windowBlurSupported = remember(context, state.isPowerSave) { GlassWindowBlur.isSupported(context) }
    val glassTheme = GlassThemeState(
        requestedMode = state.glassMode,
        effectiveMode = effectiveGlass,
        windowBlurActive = effectiveGlass == GlassMode.On && windowBlurSupported,
        accentPreset = state.accentPreset,
        terminalScheme = state.terminalScheme
    )

    LaunchedEffect(state.hapticEvent) {
        val event = state.hapticEvent ?: return@LaunchedEffect
        if (event.isError) HapticCompat.reject(rootView) else HapticCompat.confirm(rootView)
    }

    CompositionLocalProvider(LocalGlassTheme provides glassTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            GlassBackdropLayer(
                glassEnabled = effectiveGlass != GlassMode.Off,
                accentPreset = state.accentPreset,
                terminalScheme = state.terminalScheme
            )

            Column(modifier = Modifier.fillMaxSize()) {
                TopBar(
                    sessions = state.sessions,
                    activeId = state.activeId,
                    onSelectSession = cb.onSelectSession,
                    onCloseSession = cb.onCloseSession,
                    onOpenLauncher = cb.onOpenLauncher,
                    onOpenSwitcher = cb.onOpenSwitcher,
                    onOpenSettings = cb.onOpenSettings,
                    onQuickLaunchShell = cb.onQuickLaunchShell,
                    needsBatteryAttention = state.needsBatteryAttention
                )

                TerminalViewport(
                    activeSession = activeSession,
                    terminalSession = terminalSession,
                    fontSizeSp = state.fontSizeSp,
                    onFontSizeChange = cb.onFontSizeChange,
                    isSheetOpen = state.sheet != null,
                    banner = state.banner,
                    recentProjects = state.recentProjects,
                    homePath = state.homePath,
                    installedAgents = state.installedAgents,
                    holder = viewportHolder,
                    onBindView = cb.onBindView,
                    onUnbindView = cb.onUnbindView,
                    onQuickLaunchAgent = cb.onQuickLaunchAgent,
                    onLaunchAgent = cb.onOpenLauncher,
                    onRestartSession = cb.onRestartSession,
                    onGrantStorage = cb.onGrantStorage,
                    onFixBattery = cb.onFixBattery,
                    onRunInstallCommand = cb.onCopyInstallCommand,
                    onDismissBanner = cb.onDismissBanner,
                    onTerminalTapped = {},
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )

                Column(modifier = Modifier.fillMaxWidth().agentBottomInsets()) {
                    val attachments = activeSession?.attachments.orEmpty()
                    if (attachments.isNotEmpty()) {
                        AttachmentChipRow(
                            attachments = attachments,
                            onChipClick = { chip ->
                                if (chip is AttachmentUi.Ready) cb.onOpenPreview(chip.id)
                            },
                            onRetry = cb.onRetryAttachment,
                            onRemove = cb.onRemoveAttachment
                        )
                    }

                    if (state.actionTrayOpen && activeSession != null) {
                        ActionTray(
                            hasActiveSession = true,
                            snippets = state.snippets,
                            onSendLeft = { viewportHolder.sendArrow(PtySpawner.ArrowDirection.Left, cb.onSendLeft) },
                            onSendRight = { viewportHolder.sendArrow(PtySpawner.ArrowDirection.Right, cb.onSendRight) },
                            onSendUp = { viewportHolder.sendArrow(PtySpawner.ArrowDirection.Up, cb.onSendUp) },
                            onSendDown = { viewportHolder.sendArrow(PtySpawner.ArrowDirection.Down, cb.onSendDown) },
                            onSendShiftTab = cb.onSendShiftTab,
                            onSendHome = cb.onSendHome,
                            onSendEnd = cb.onSendEnd,
                            onPaste = cb.onPaste,
                            onRunSnippet = cb.onRunSnippet,
                            onAddSnippet = cb.onAddSnippet,
                            onDeleteSnippet = cb.onDeleteSnippet
                        )
                    }

                    if (activeSession?.agent == Agent.Shell) {
                        ShellExtraKeysBar(
                            hasActiveSession = true,
                            onPickImage = cb.onPickImage,
                            onPickFile = cb.onPickFile,
                            onPasteImage = cb.onPasteImage,
                            reloadTick = state.extraKeysReloadTick,
                            viewportHolder = viewportHolder
                        )
                    } else {
                        AgentActionBar(
                            hasActiveSession = activeSession != null,
                            onPickImage = cb.onPickImage,
                            onPickFile = cb.onPickFile,
                            onPasteImage = cb.onPasteImage,
                            onSendEscape = cb.onSendEscape,
                            onSendTab = cb.onSendTab,
                            onSendCtrlC = cb.onSendCtrlC,
                            onSendSlash = { viewportHolder.sendSlash(cb.onSendSlash) },
                            onSendEnter = cb.onSendEnter,
                            trayOpen = state.actionTrayOpen,
                            onToggleTray = cb.onToggleActionTray,
                            ctrlMode = viewportHolder.ctrlKeys.mode,
                            onCtrlTap = viewportHolder.ctrlKeys::tap,
                            onCtrlLongPress = viewportHolder.ctrlKeys::longPress
                        )
                    }
                }
            }

            RenderActiveSheet(state = state, cb = cb)
        }
    }
}

@Composable
private fun RenderActiveSheet(state: AppUiState, cb: AgentTermCallbacks) {
    val activeSession = state.activeSession
    when (val sheet = state.sheet) {
        SheetState.Launcher -> LauncherSheet(
            recentProjects = state.recentProjects,
            defaultProject = state.recentProjects.firstOrNull().orEmpty(),
            homePath = state.homePath,
            initialAgent = state.lastAgent,
            initialProfileId = state.lastProfileId,
            installedAgents = state.installedAgents,
            profiles = state.vault.profiles,
            onPickProjectFolder = cb.onPickProjectFolder,
            onCopyInstallCommand = cb.onCopyInstallCommand,
            onLaunch = cb.onLaunchAgent,
            onDismiss = cb.onDismissSheet
        )
        SheetState.Settings -> SettingsSheet(
            glassMode = state.glassMode,
            accentPreset = state.accentPreset,
            terminalScheme = state.terminalScheme,
            fontSizeSp = state.fontSizeSp,
            keepAliveEnabled = state.keepAliveEnabled,
            wakeLockHeld = state.wakeLockHeld,
            batteryUnrestricted = state.batteryUnrestricted,
            vaultProfileCount = state.vault.profiles.size,
            onSelectGlassMode = cb.onSelectGlassMode,
            onSelectAccentPreset = cb.onSelectAccentPreset,
            onSelectTerminalScheme = cb.onSelectTerminalScheme,
            onFontSizeChange = cb.onFontSizeChange,
            onToggleKeepAlive = cb.onToggleKeepAlive,
            onFixBattery = cb.onFixBattery,
            onOpenAppNetworkSettings = cb.onOpenAppNetworkSettings,
            onOpenVault = cb.onOpenVault,
            onDismiss = cb.onDismissSheet
        )
        SheetState.SessionSwitcher -> SessionSwitcherSheet(
            sessions = state.sessions,
            activeId = state.activeId,
            onSelectSession = cb.onSelectSession,
            onRenameSession = cb.onRenameSession,
            onRestartSession = cb.onRestartSessionById,
            onDuplicateSession = cb.onDuplicateSession,
            onCloseSession = cb.onCloseSession,
            onCloseAll = cb.onCloseAllSessions,
            onOpenLauncher = cb.onOpenLauncher,
            onDismiss = cb.onDismissSheet
        )
        SheetState.Vault -> VaultSheet(
            state = state.vault,
            onRetryLoad = cb.onRetryVaultLoad,
            onTestProfile = cb.onTestVaultProfile,
            onSaveProfile = cb.onSaveVaultProfile,
            onDeleteProfile = cb.onDeleteVaultProfile,
            onDismiss = cb.onDismissSheet
        )
        is SheetState.Preview -> {
            val target = activeSession?.attachments
                ?.filterIsInstance<AttachmentUi.Ready>()
                ?.firstOrNull { it.id == sheet.id }
            if (target != null) PreviewSheet(attachment = target, onDismiss = cb.onDismissSheet)
        }
        null -> Unit
    }
}
