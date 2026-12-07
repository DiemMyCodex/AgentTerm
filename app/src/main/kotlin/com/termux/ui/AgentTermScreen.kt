package com.termux.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import com.termux.state.Agent
import com.termux.state.AppUiState
import com.termux.state.AttachmentUi
import com.termux.state.SheetState
import com.termux.state.VaultProfileUi
import com.termux.terminal.TerminalSession
import com.termux.ui.actionbar.AgentActionBar
import com.termux.ui.attach.AttachmentChipRow
import com.termux.ui.sheets.LauncherSheet
import com.termux.ui.sheets.PreviewSheet
import com.termux.ui.sheets.VaultSheet
import com.termux.ui.terminal.TerminalViewport
import com.termux.ui.terminal.TerminalViewportHolder
import com.termux.ui.terminal.agentBottomInsets
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.Tokens
import com.termux.ui.topbar.TopBar
import com.termux.view.TerminalView

@Composable
fun AgentTermScreen(
    state: AppUiState,
    terminalSession: TerminalSession?,
    fontSizeSp: Int,
    onBindView: (TerminalView) -> Unit,
    onUnbindView: (TerminalView) -> Unit,
    onSelectSession: (String) -> Unit,
    onCloseSession: (String) -> Unit,
    onOpenLauncher: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenPreview: (String) -> Unit,
    onDismissSheet: () -> Unit,
    onPickProjectFolder: () -> Unit,
    onLaunchAgent: (Agent, String, VaultProfileUi?) -> Unit,
    onRestartSession: () -> Unit,
    onGrantStorage: () -> Unit,
    onCopyInstallCommand: (String) -> Unit,
    onDismissBanner: () -> Unit,
    onAttachClick: () -> Unit,
    onAttachToggleMode: () -> Unit,
    onRetryAttachment: (AttachmentUi.Failed) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSendEscape: () -> Unit,
    onSendTab: () -> Unit,
    onSendCtrlC: () -> Unit,
    onSendUp: () -> Unit,
    onSendDown: () -> Unit,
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

    LaunchedEffect(state.hapticEvent) {
        val event = state.hapticEvent ?: return@LaunchedEffect
        if (event.isError) HapticCompat.reject(rootView) else HapticCompat.confirm(rootView)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Tokens.canvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                sessions = state.sessions,
                activeId = state.activeId,
                metricsText = state.metricsText,
                onSelectSession = onSelectSession,
                onCloseSession = onCloseSession,
                onOpenLauncher = onOpenLauncher,
                onOpenVault = onOpenVault
            )

            TerminalViewport(
                activeSession = activeSession,
                terminalSession = terminalSession,
                fontSizeSp = fontSizeSp,
                isSheetOpen = state.sheet != null,
                banner = state.banner,
                holder = viewportHolder,
                onBindView = onBindView,
                onUnbindView = onUnbindView,
                onLaunchAgent = onOpenLauncher,
                onRestartSession = onRestartSession,
                onGrantStorage = onGrantStorage,
                onCopyInstallCommand = onCopyInstallCommand,
                onDismissBanner = onDismissBanner,
                onTerminalTapped = {},
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Tokens.surface)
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

                AgentActionBar(
                    hasActiveSession = activeSession != null,
                    attachMode = state.attachMode,
                    onAttachClick = onAttachClick,
                    onAttachToggleMode = onAttachToggleMode,
                    onSendEscape = onSendEscape,
                    onSendTab = onSendTab,
                    onSendCtrlC = onSendCtrlC,
                    onSendUp = onSendUp,
                    onSendDown = onSendDown,
                    onSendSlash = onSendSlash,
                    onPaste = onPaste
                )
            }
        }

        when (val sheet = state.sheet) {
            SheetState.Launcher -> {
                LauncherSheet(
                    recentProjects = state.recentProjects,
                    defaultProject = state.recentProjects.firstOrNull().orEmpty(),
                    profiles = state.vault.profiles,
                    onPickProjectFolder = onPickProjectFolder,
                    onLaunch = onLaunchAgent,
                    onDismiss = onDismissSheet
                )
            }
            SheetState.Vault -> {
                VaultSheet(
                    state = state.vault,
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
