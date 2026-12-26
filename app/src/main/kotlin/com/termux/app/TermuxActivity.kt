package com.termux.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.DocumentsContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.termux.R
import com.termux.shared.termux.TermuxConstants
import com.termux.state.AttachKind
import com.termux.state.GlassSettingsStore
import com.termux.state.KeepAlivePolicy
import com.termux.state.PtySpawner
import com.termux.state.SessionViewModel
import com.termux.ui.AgentTermCallbacks
import com.termux.ui.AgentTermScreen
import com.termux.ui.terminal.ImeInsets
import com.termux.ui.theme.AgentTermTheme

class TermuxActivity : ComponentActivity() {

    private val viewModel: SessionViewModel by viewModels()
    private var serviceBound = false
    private var reloadReceiverRegistered = false

    private val reloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = viewModel.bumpExtraKeysReload()
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? TermuxService.LocalBinder ?: return
            viewModel.onServiceBound(binder.service)
        }

        override fun onServiceDisconnected(name: ComponentName?) = viewModel.onServiceUnbound()
    }

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.WRITE_EXTERNAL_STORAGE] == true &&
            result[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        if (granted) TermuxInstaller.setupStorageSymlinks(this)
        viewModel.onStoragePermissionUpdated()
        if (!granted && !ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        ) {
            openAppSettings()
        }
    }

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.attachUri(uri, AttachKind.Image) }

    private val imageFallbackLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.attachUri(uri, AttachKind.Image) }

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.attachUri(uri, AttachKind.File) }

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri == null) return@registerForActivityResult
        val resolved = resolveTreePath(treeUri)
        if (resolved != null) {
            viewModel.addRecentProject(resolved)
        } else {
            Toast.makeText(this, R.string.launcher_folder_unsupported, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ImeInsets.configureWindow(this)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            AgentTermTheme {
                AgentTermScreen(
                    state = state,
                    terminalSession = viewModel.terminalSessionFor(state.activeId),
                    cb = buildCallbacks(state.keepAliveEnabled)
                )
            }
        }

        TermuxInstaller.setupBootstrapIfNeeded(this) { viewModel.onBootstrapReady() }
        val serviceIntent = Intent(this, TermuxService::class.java)
        startService(serviceIntent)
        serviceBound = bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun buildCallbacks(keepAliveEnabled: Boolean) = AgentTermCallbacks(
        onFontSizeChange = viewModel::setFontSizeSp,
        onBindView = viewModel::bindTerminalView,
        onUnbindView = viewModel::unbindTerminalView,
        onSelectSession = viewModel::selectSession,
        onRenameSession = viewModel::renameSession,
        onRestartSessionById = viewModel::restartSession,
        onDuplicateSession = viewModel::duplicateSession,
        onCloseSession = viewModel::closeSession,
        onCloseAllSessions = viewModel::closeAllSessions,
        onOpenLauncher = viewModel::openLauncher,
        onOpenSwitcher = viewModel::openSwitcher,
        onOpenSettings = viewModel::openSettings,
        onQuickLaunchAgent = viewModel::quickLaunchAgent,
        onQuickLaunchShell = viewModel::launchShellQuick,
        onOpenVault = viewModel::openVault,
        onSelectGlassMode = viewModel::setGlassMode,
        onSelectAccentPreset = viewModel::setAccentPreset,
        onSelectTerminalScheme = viewModel::setTerminalScheme,
        onOpenPreview = viewModel::openPreview,
        onDismissSheet = viewModel::dismissSheet,
        onPickProjectFolder = { folderPickerLauncher.launch(null) },
        onLaunchAgent = viewModel::launchAgent,
        onRestartSession = viewModel::restartActiveSession,
        onGrantStorage = ::requestStorageAccess,
        onFixBattery = { KeepAlivePolicy.requestUnrestrictedBattery(this) },
        onToggleKeepAlive = { viewModel.setKeepAliveEnabled(!keepAliveEnabled) },
        onOpenAppNetworkSettings = { KeepAlivePolicy.openAppInfoSettings(this) },
        onCopyInstallCommand = ::runOrCopyInstallCommand,
        onDismissBanner = viewModel::dismissBanner,
        onPickImage = ::pickAttachmentImage,
        onPickFile = { filePickerLauncher.launch(arrayOf("*/*")) },
        onPasteImage = ::pasteImageFromClipboard,
        onRetryAttachment = viewModel::retryAttachment,
        onRemoveAttachment = viewModel::removeAttachment,
        onSendEscape = { viewModel.sendRaw("\u001b") },
        onSendTab = { viewModel.sendRaw("\t") },
        onSendCtrlC = { viewModel.sendRaw("\u0003") },
        onSendEnter = { viewModel.sendRaw("\r") },
        onSendShiftTab = { viewModel.sendRaw("\u001b[Z") },
        onSendHome = { viewModel.sendRaw("\u001b[H") },
        onSendEnd = { viewModel.sendRaw("\u001b[F") },
        onSendUp = { viewModel.sendArrow(PtySpawner.ArrowDirection.Up) },
        onSendDown = { viewModel.sendArrow(PtySpawner.ArrowDirection.Down) },
        onSendLeft = { viewModel.sendArrow(PtySpawner.ArrowDirection.Left) },
        onSendRight = { viewModel.sendArrow(PtySpawner.ArrowDirection.Right) },
        onSendSlash = { viewModel.sendRaw("/") },
        onPaste = viewModel::pasteClipboard,
        onToggleActionTray = viewModel::toggleActionTray,
        onRunSnippet = viewModel::runSnippet,
        onAddSnippet = viewModel::addSnippet,
        onDeleteSnippet = viewModel::deleteSnippet,
        onRetryVaultLoad = viewModel::loadVault,
        onTestVaultProfile = viewModel::testVaultProfile,
        onSaveVaultProfile = viewModel::saveVaultProfile,
        onDeleteVaultProfile = viewModel::deleteVaultProfile
    )

    override fun onResume() {
        super.onResume()
        if (!reloadReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                reloadReceiver,
                IntentFilter(TermuxConstants.TERMUX_APP.TERMUX_ACTIVITY.ACTION_RELOAD_STYLE),
                ContextCompat.RECEIVER_EXPORTED
            )
            reloadReceiverRegistered = true
        }
        viewModel.refreshPowerSave(GlassSettingsStore.isPowerSave(this))
        viewModel.refreshBatteryUnrestricted(KeepAlivePolicy.isIgnoringBatteryOptimizations(this))
        viewModel.onStoragePermissionUpdated()
    }

    override fun onDestroy() {
        if (reloadReceiverRegistered) {
            unregisterReceiver(reloadReceiver)
            reloadReceiverRegistered = false
        }
        if (serviceBound) {
            unbindService(serviceConnection)
            serviceBound = false
        }
        viewModel.onServiceUnbound()
        super.onDestroy()
    }

    private fun requestStorageAccess() {
        storagePermissionLauncher.launch(
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        )
    }

    private fun openAppSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    private fun runOrCopyInstallCommand(command: String) {
        if (!viewModel.runInstallCommand(command)) {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            cm.setPrimaryClip(ClipData.newPlainText("install_command", command))
            Toast.makeText(this, R.string.action_copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun pickAttachmentImage() {
        val canUsePhotoPicker = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ||
            ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(this)
        if (canUsePhotoPicker) {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            imageFallbackLauncher.launch(arrayOf("image/*"))
        }
    }

    private fun pasteImageFromClipboard() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val uri = cm?.primaryClip?.let { data ->
            (0 until data.itemCount).firstNotNullOfOrNull { index -> data.getItemAt(index).uri }
        }
        val mime = uri?.let { contentResolver.getType(it) }
        if (uri == null || mime == null || !mime.startsWith("image/")) {
            Toast.makeText(this, R.string.attach_no_clipboard_image, Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.attachUri(uri, AttachKind.Image)
    }

    private fun resolveTreePath(uri: Uri?): String? {
        uri ?: return null
        val docId = DocumentsContract.getTreeDocumentId(uri) ?: return null
        val parts = docId.split(":", limit = 2)
        return if (parts.size == 2 && parts[0].equals("primary", ignoreCase = true)) "/sdcard/${parts[1]}" else null
    }

    companion object {
        @JvmStatic
        fun newInstance(context: Context): Intent =
            Intent(context, TermuxActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

        @JvmStatic
        fun startTermuxActivity(context: Context) = context.startActivity(newInstance(context))

        @Suppress("UNUSED_PARAMETER")
        @JvmStatic
        fun updateTermuxActivityStyling(context: Context, recreate: Boolean) = Unit
    }
}
