package com.termux.ui

import com.termux.state.AccentPreset
import com.termux.state.Agent
import com.termux.state.AttachmentUi
import com.termux.state.GlassMode
import com.termux.state.SnippetItem
import com.termux.state.TerminalScheme
import com.termux.state.VaultProfileUi
import com.termux.view.TerminalView

data class AgentTermCallbacks(
    val onFontSizeChange: (Int) -> Unit,
    val onBindView: (TerminalView) -> Unit,
    val onUnbindView: (TerminalView) -> Unit,
    val onSelectSession: (String) -> Unit,
    val onRenameSession: (String, String) -> Unit,
    val onRestartSessionById: (String) -> Unit,
    val onDuplicateSession: (String) -> Unit,
    val onCloseSession: (String) -> Unit,
    val onCloseAllSessions: () -> Unit,
    val onOpenLauncher: () -> Unit,
    val onOpenSwitcher: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onQuickLaunchAgent: (Agent, String) -> Unit,
    val onQuickLaunchShell: () -> Unit,
    val onOpenVault: () -> Unit,
    val onSelectGlassMode: (GlassMode) -> Unit,
    val onSelectAccentPreset: (AccentPreset) -> Unit,
    val onSelectTerminalScheme: (TerminalScheme) -> Unit,
    val onOpenPreview: (String) -> Unit,
    val onDismissSheet: () -> Unit,
    val onPickProjectFolder: () -> Unit,
    val onLaunchAgent: (Agent, String, VaultProfileUi?) -> Unit,
    val onRestartSession: () -> Unit,
    val onGrantStorage: () -> Unit,
    val onFixBattery: () -> Unit,
    val onToggleKeepAlive: () -> Unit,
    val onOpenAppNetworkSettings: () -> Unit,
    val onCopyInstallCommand: (String) -> Unit,
    val onDismissBanner: () -> Unit,
    val onPickImage: () -> Unit,
    val onPickFile: () -> Unit,
    val onPasteImage: () -> Unit,
    val onRetryAttachment: (AttachmentUi.Failed) -> Unit,
    val onRemoveAttachment: (String) -> Unit,
    val onSendEscape: () -> Unit,
    val onSendTab: () -> Unit,
    val onSendCtrlC: () -> Unit,
    val onSendEnter: () -> Unit,
    val onSendShiftTab: () -> Unit,
    val onSendHome: () -> Unit,
    val onSendEnd: () -> Unit,
    val onSendUp: () -> Unit,
    val onSendDown: () -> Unit,
    val onSendLeft: () -> Unit,
    val onSendRight: () -> Unit,
    val onSendSlash: () -> Unit,
    val onPaste: () -> Unit,
    val onToggleActionTray: () -> Unit,
    val onRunSnippet: (SnippetItem) -> Unit,
    val onAddSnippet: (String, String) -> Unit,
    val onDeleteSnippet: (String) -> Unit,
    val onRetryVaultLoad: () -> Unit,
    val onTestVaultProfile: (VaultProfileUi) -> Unit,
    val onSaveVaultProfile: (String?, String, String, String) -> Unit,
    val onDeleteVaultProfile: (String) -> Unit
)
