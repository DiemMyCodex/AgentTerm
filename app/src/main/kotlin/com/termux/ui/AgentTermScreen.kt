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
import com.termux.state.VaultProfileUi
import com.termux.terminal.TerminalSession
import com.termux.ui.actionbar.AgentActionBar
import com.termux.ui.actionbar.ShellExtraKeysBar
import com.termux.ui.attach.AttachmentChipRow
import com.termux.ui.sheets.LauncherSheet
import com.termux.ui.sheets.PreviewSheet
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
import com.termux.view.TerminalView

@Composable
fun AgentTermScreen(
    state: AppUiState,
    terminalSession: TerminalSession?,
    fontSizeSp: Int,
    onFontSizeChange: (Int) -> Unit,
    onBindView: (TerminalView) -> Unit,
    onUnbindView: (TerminalView) -> Unit,
    onSelectSession: (String) -> Unit,
    onCloseSession: (String) -> Unit,
    onOpenLauncher: () -> Unit,
    onQuickLaunchShell: () -> Unit,
    onOpenVault: () -> Unit,
    onSelectGlassMode: (GlassMode) -> Unit,
    onOpenPreview: (String) -> Unit,
    onDismissSheet: () -> Unit,
    onPickProjectFolder: () -> Unit,
    onLaunchAgent: (Agent, String, VaultProfileUi?) -> Unit,
    onRestartSession: () -> Unit,
    onGrantStorage: () -> Unit,
    onFixBattery: () -> Unit = {},
    onToggleKeepAlive: () -> Unit = {},
    onOpenAppNetworkSettings: () -> Unit = {},
    onCopyInstallCommand: (String) -> Unit,
    onDismissBanner: () -> Unit,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onPasteImage: () -> Unit,
    onRetryAttachment: (AttachmentUi.Failed) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSendEscape: () -> Unit,
    onSendTab: () -> Unit,
    onSendCtrlC: () -> Unit,
    onSendUp: () -> Unit,
    onSendDown: () -> Unit,
    onSendLeft: () -> Unit = {},
    onSendRight: () -> Unit = {},
    onSendSlash: () -> Unit,
    onPaste: () -> Unit,
    onRetryVaultLoad: () -> Unit,
    onTestVaultProfile: (VaultProfileUi) -> Unit,
    onSaveVaultProfile: (String?, String, String, String) -> Unit,
    onDeleteVaultProfile: (String) -> Unit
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
        windowBlurActive = effectiveGlass == GlassMode.On && windowBlurSupported
    )

    LaunchedEffect(state.hapticEvent) {
        val event = state.hapticEvent ?: return@LaunchedEffect
        if (event.isError) HapticCompat.reject(rootView) else HapticCompat.confirm(rootView)
    }

    CompositionLocalProvider(LocalGlassTheme provides glassTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            GlassBackdropLayer(glassEnabled = effectiveGlass != GlassMode.Off)

            Column(modifier = Modifier.fillMaxSize()) {
                TopBar(
                    sessions = state.sessions,
                    activeId = state.activeId,
                    metricsText = state.metricsText,
                    onSelectSession = onSelectSession,
                    onCloseSession = onCloseSession,
                    onOpenLauncher = onOpenLauncher,
                    onOpenVault = onOpenVault,
                    onQuickLaunchShell = onQuickLaunchShell,
                    keepAliveEnabled = state.keepAliveEnabled,
                    wakeLockHeld = state.wakeLockHeld,
                    batteryUnrestricted = state.batteryUnrestricted,
                    onShieldClick = {
                        if (state.keepAliveEnabled && !state.batteryUnrestricted) onFixBattery()
                        else onOpenVault()
                    }
                )

                TerminalViewport(
                    activeSession = activeSession,
                    terminalSession = terminalSession,
                    fontSizeSp = fontSizeSp,
                    onFontSizeChange = onFontSizeChange,
                    isSheetOpen = state.sheet != null,
                    banner = state.banner,
                    holder = viewportHolder,
                    onBindView = onBindView,
                    onUnbindView = onUnbindView,
                    onLaunchAgent = onOpenLauncher,
                    onRestartSession = onRestartSession,
                    onGrantStorage = onGrantStorage,
                    onFixBattery = onFixBattery,
                    onRunInstallCommand = onCopyInstallCommand,
                    onDismissBanner = onDismissBanner,
                    onTerminalTapped = {},
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .agentBottomInsets()
                ) {
                    val attachments = activeSession?.attachments.orEmpty()
                    if (attachments.isNotEmpty()) {
                        AttachmentChipRow(
                            attachments = attachments,
                            onChipClick = { chip ->
                                if (chip is AttachmentUi.Ready) onOpenPreview(chip.id)
                            },
                            onRetry = onRetryAttachment,
                            onRemove = onRemoveAttachment
                        )
                    }

                    if (activeSession?.agent == Agent.Shell) {
                        ShellExtraKeysBar(
                            hasActiveSession = true,
                            onPickImage = onPickImage,
                            onPickFile = onPickFile,
                            onPasteImage = onPasteImage,
                            reloadTick = state.extraKeysReloadTick,
                            viewportHolder = viewportHolder
                        )
                    } else {
                        AgentActionBar(
                            hasActiveSession = activeSession != null,
                            onPickImage = onPickImage,
                            onPickFile = onPickFile,
                            onPasteImage = onPasteImage,
                            onSendEscape = onSendEscape,
                            onSendTab = onSendTab,
                            onSendCtrlC = onSendCtrlC,
                            onSendUp = {
                                viewportHolder.sendArrow(PtySpawner.ArrowDirection.Up) { onSendUp() }
                            },
                            onSendDown = {
                                viewportHolder.sendArrow(PtySpawner.ArrowDirection.Down) { onSendDown() }
                            },
                            onSendLeft = {
                                viewportHolder.sendArrow(PtySpawner.ArrowDirection.Left) { onSendLeft() }
                            },
                            onSendRight = {
                                viewportHolder.sendArrow(PtySpawner.ArrowDirection.Right) { onSendRight() }
                            },
                            onSendSlash = { viewportHolder.sendSlash { onSendSlash() } },
                            onPaste = onPaste,
                            ctrlMode = viewportHolder.ctrlKeys.mode,
                            onCtrlTap = viewportHolder.ctrlKeys::tap,
                            onCtrlLongPress = viewportHolder.ctrlKeys::longPress
                        )
                    }
                }
            }

            when (val sheet = state.sheet) {
                SheetState.Launcher -> {
                    LauncherSheet(
                        recentProjects = state.recentProjects,
                        defaultProject = state.recentProjects.firstOrNull().orEmpty(),
                        homePath = state.homePath,
                        initialAgent = state.lastAgent,
                        initialProfileId = state.lastProfileId,
                        profiles = state.vault.profiles,
                        onPickProjectFolder = onPickProjectFolder,
                        onLaunch = onLaunchAgent,
                        onDismiss = onDismissSheet
                    )
                }
                SheetState.Vault -> {
                    VaultSheet(
                        state = state.vault,
                        glassMode = state.glassMode,
                        keepAliveEnabled = state.keepAliveEnabled,
                        wakeLockHeld = state.wakeLockHeld,
                        batteryUnrestricted = state.batteryUnrestricted,
                        onSelectGlassMode = onSelectGlassMode,
                        onToggleKeepAlive = onToggleKeepAlive,
                        onFixBattery = onFixBattery,
                        onOpenAppNetworkSettings = onOpenAppNetworkSettings,
                        onRetryLoad = onRetryVaultLoad,
                        onTestProfile = onTestVaultProfile,
                        onSaveProfile = onSaveVaultProfile,
                        onDeleteProfile = onDeleteVaultProfile,
                        onDismiss = onDismissSheet
                    )
                }
                is SheetState.Preview -> {
                    val target = activeSession?.attachments
                        ?.filterIsInstance<AttachmentUi.Ready>()
                        ?.firstOrNull { it.id == sheet.id }
                    if (target != null) {
                        PreviewSheet(attachment = target, onDismiss = onDismissSheet)
                    }
                }
                null -> Unit
            }
        }
    }
}
