package com.termux.ui.actionbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.AttachKind
import com.termux.ui.attach.AttachButton
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.Tokens

@Composable
fun AgentActionBar(
    hasActiveSession: Boolean,
    attachMode: AttachKind,
    onAttachClick: () -> Unit,
    onAttachToggleMode: () -> Unit,
    onSendEscape: () -> Unit,
    onSendTab: () -> Unit,
    onSendCtrlC: () -> Unit,
    onSendUp: () -> Unit,
    onSendDown: () -> Unit,
    onSendSlash: () -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val stroke = Tokens.hairlineWidth(density)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Tokens.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stroke)
                .background(Tokens.hairline)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(Tokens.actionBarHeight),
            contentAlignment = Alignment.Center
        ) {
            val minWidthNeeded = (8 * 44 + 24 + 7 * 4).dp
            val useScrollable = maxWidth < minWidthNeeded

            if (useScrollable) {
                ScrollableActionRow(
                    hasActiveSession = hasActiveSession,
                    attachMode = attachMode,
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
            } else {
                FixedActionRow(
                    hasActiveSession = hasActiveSession,
                    attachMode = attachMode,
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
    }
}

@Composable
private fun FixedActionRow(
    hasActiveSession: Boolean,
    attachMode: AttachKind,
    onAttachClick: () -> Unit,
    onAttachToggleMode: () -> Unit,
    onSendEscape: () -> Unit,
    onSendTab: () -> Unit,
    onSendCtrlC: () -> Unit,
    onSendUp: () -> Unit,
    onSendDown: () -> Unit,
    onSendSlash: () -> Unit,
    onPaste: () -> Unit
) {
    val escLabel = stringResource(R.string.action_esc)
    val tabLabel = stringResource(R.string.action_tab)
    val ctrlCLabel = stringResource(R.string.action_ctrl_c)
    val slashLabel = stringResource(R.string.action_slash)
    val upDesc = stringResource(R.string.cd_arrow_up)
    val downDesc = stringResource(R.string.cd_arrow_down)
    val pasteDesc = stringResource(R.string.cd_paste)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Tokens.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(Tokens.space4),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AttachButton(
            mode = attachMode,
            enabled = hasActiveSession,
            onClick = onAttachClick,
            onLongPress = onAttachToggleMode,
            modifier = Modifier.weight(1f)
        )
        ExtraKey(
            label = escLabel,
            description = escLabel,
            enabled = hasActiveSession,
            onAction = onSendEscape,
            modifier = Modifier.weight(1f)
        )
        ExtraKey(
            label = tabLabel,
            description = tabLabel,
            enabled = hasActiveSession,
            onAction = onSendTab,
            modifier = Modifier.weight(1f)
        )
        ExtraKey(
            label = ctrlCLabel,
            description = ctrlCLabel,
            enabled = hasActiveSession,
            onAction = onSendCtrlC,
            modifier = Modifier.weight(1f)
        )
        ExtraKey(
            icon = Lucide.ArrowUp,
            description = upDesc,
            enabled = hasActiveSession,
            repeatable = true,
            onAction = onSendUp,
            modifier = Modifier.weight(1f)
        )
        ExtraKey(
            icon = Lucide.ArrowDown,
            description = downDesc,
            enabled = hasActiveSession,
            repeatable = true,
            onAction = onSendDown,
            modifier = Modifier.weight(1f)
        )
        ExtraKey(
            label = slashLabel,
            description = slashLabel,
            enabled = hasActiveSession,
            onAction = onSendSlash,
            modifier = Modifier.weight(1f)
        )
        ExtraKey(
            icon = Lucide.ClipboardPaste,
            description = pasteDesc,
            enabled = hasActiveSession,
            onAction = onPaste,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ScrollableActionRow(
    hasActiveSession: Boolean,
    attachMode: AttachKind,
    onAttachClick: () -> Unit,
    onAttachToggleMode: () -> Unit,
    onSendEscape: () -> Unit,
    onSendTab: () -> Unit,
    onSendCtrlC: () -> Unit,
    onSendUp: () -> Unit,
    onSendDown: () -> Unit,
    onSendSlash: () -> Unit,
    onPaste: () -> Unit
) {
    val escLabel = stringResource(R.string.action_esc)
    val tabLabel = stringResource(R.string.action_tab)
    val ctrlCLabel = stringResource(R.string.action_ctrl_c)
    val slashLabel = stringResource(R.string.action_slash)
    val upDesc = stringResource(R.string.cd_arrow_up)
    val downDesc = stringResource(R.string.cd_arrow_down)
    val pasteDesc = stringResource(R.string.cd_paste)

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Tokens.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(Tokens.space4),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "attach") {
            AttachButton(mode = attachMode, enabled = hasActiveSession, onClick = onAttachClick, onLongPress = onAttachToggleMode)
        }
        item(key = "esc") { ExtraKey(label = escLabel, description = escLabel, enabled = hasActiveSession, onAction = onSendEscape) }
        item(key = "tab") { ExtraKey(label = tabLabel, description = tabLabel, enabled = hasActiveSession, onAction = onSendTab) }
        item(key = "ctrl_c") {
            ExtraKey(label = ctrlCLabel, description = ctrlCLabel, enabled = hasActiveSession, onAction = onSendCtrlC)
        }
        item(key = "up") {
            ExtraKey(icon = Lucide.ArrowUp, description = upDesc, enabled = hasActiveSession, repeatable = true, onAction = onSendUp)
        }
        item(key = "down") {
            ExtraKey(icon = Lucide.ArrowDown, description = downDesc, enabled = hasActiveSession, repeatable = true, onAction = onSendDown)
        }
        item(key = "slash") {
            ExtraKey(label = slashLabel, description = slashLabel, enabled = hasActiveSession, onAction = onSendSlash)
        }
        item(key = "paste") {
            ExtraKey(icon = Lucide.ClipboardPaste, description = pasteDesc, enabled = hasActiveSession, onAction = onPaste)
        }
    }
}
