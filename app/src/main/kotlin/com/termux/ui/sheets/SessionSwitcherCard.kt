package com.termux.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.PtyState
import com.termux.state.SessionUi
import com.termux.ui.icons.AgentIcons
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.cardRadius
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.pressSpringScale

@Composable
fun SwitcherSessionCard(
    session: SessionUi,
    title: String,
    active: Boolean,
    isRenaming: Boolean,
    renameText: String,
    stroke: Dp,
    onRenameTextChange: (String) -> Unit,
    onStartRename: () -> Unit,
    onConfirmRename: () -> Unit,
    onCancelRename: () -> Unit,
    onSelect: () -> Unit,
    onRestart: () -> Unit,
    onDuplicate: () -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalGlassTheme.current
    val cardShape = RoundedCornerShape(glass.cardRadius())
    val agentTint = Tokens.agentColor(session.agent)
    val dotColor = when (session.pty) {
        PtyState.Alive -> Tokens.statusAlive
        is PtyState.Exited, is PtyState.SpawnFailed -> Tokens.statusDead
        PtyState.Starting -> Tokens.textTertiary
    }
    val statusLabel = when (val pty = session.pty) {
        PtyState.Alive -> stringResource(R.string.pty_status_running)
        PtyState.Starting -> stringResource(R.string.pty_status_starting)
        is PtyState.Exited -> stringResource(R.string.exited_with_code, pty.code)
        is PtyState.SpawnFailed -> stringResource(R.string.spawn_failed, pty.reason)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassThinSurface(glass = glass, shape = cardShape, solidStroke = stroke, selected = active)
            .padding(Tokens.space12),
        verticalArrangement = Arrangement.spacedBy(Tokens.space8)
    ) {
        if (isRenaming) {
            OutlinedTextField(
                value = renameText,
                onValueChange = onRenameTextChange,
                label = { Text(stringResource(R.string.title_rename_session)) },
                singleLine = true,
                textStyle = AgentTypography.body,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                TextActionChip(stringResource(R.string.vault_cancel), onCancelRename, Modifier.weight(1f))
                TextActionChip(stringResource(R.string.action_rename_session_confirm), onConfirmRename, Modifier.weight(1f), true)
            }
        } else {
            val rowSrc = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = rowSrc, indication = null, role = Role.Button, onClick = onSelect),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(agentTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(AgentIcons.forAgent(session.agent), null, tint = agentTint, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(Tokens.space12))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(Tokens.ptyDotSize).clip(CircleShape).background(dotColor))
                        Text(
                            text = title,
                            style = AgentTypography.label,
                            color = Tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$statusLabel  ·  ${session.workingDir}",
                        style = AgentTypography.monoMicro,
                        color = Tokens.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space4)) {
                IconActionButton(Lucide.Pencil, stringResource(R.string.cd_edit), onStartRename, Modifier.weight(1f))
                IconActionButton(AgentIcons.Refresh, stringResource(R.string.action_restart), onRestart, Modifier.weight(1f))
                IconActionButton(Lucide.Copy, stringResource(R.string.switcher_duplicate), onDuplicate, Modifier.weight(1f))
                IconActionButton(
                    Lucide.Trash,
                    stringResource(R.string.action_close_session),
                    onClose,
                    Modifier.weight(1f),
                    tint = Tokens.statusDead
                )
            }
        }
    }
}

@Composable
private fun IconActionButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Tokens.textSecondary
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val shape = RoundedCornerShape(glass.chipRadius())
    val src = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Tokens.actionKeyMin)
            .pressSpringScale(src)
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke)
            .semantics { contentDescription = description }
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun TextActionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val shape = RoundedCornerShape(glass.chipRadius())
    val src = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Tokens.actionKeyMin)
            .pressSpringScale(src)
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke, selected = highlight)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = AgentTypography.label,
            color = if (highlight) glass.accent.primary else Tokens.textSecondary
        )
    }
}
