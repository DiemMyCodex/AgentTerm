package com.termux.ui.topbar

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.Agent
import com.termux.state.PtyState
import com.termux.state.SessionUi
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.Tokens

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SessionPill(
    session: SessionUi,
    active: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val stroke = Tokens.hairlineWidth(density)
    val view = LocalView.current
    var showMenu by remember { mutableStateOf(false) }

    val agentLabel = when (session.agent) {
        Agent.OpenCode -> stringResource(R.string.agent_opencode)
        Agent.ClaudeCode -> stringResource(R.string.agent_claude_code)
        Agent.Agy -> stringResource(R.string.agent_agy)
    }

    val dotColor = when (session.pty) {
        PtyState.Alive -> Tokens.statusAlive
        is PtyState.Exited, is PtyState.SpawnFailed -> Tokens.statusDead
        PtyState.Starting -> Tokens.textTertiary
    }

    val shape = RoundedCornerShape(Tokens.radiusPill)
    val borderWidth = if (active) 1.dp else stroke
    val borderColor = if (active) Tokens.accentBorder else Tokens.hairline

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = Tokens.touchTargetMin)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = onSelect,
                    onLongClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        showMenu = true
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .height(Tokens.pillHeight)
                    .widthIn(max = if (active) 184.dp else 140.dp)
                    .clip(shape)
                    .background(Tokens.elevated)
                    .border(width = borderWidth, color = borderColor, shape = shape)
                    .padding(horizontal = Tokens.space12),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(Tokens.ptyDotSize)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(Tokens.space8))
                Text(
                    text = agentLabel,
                    style = AgentTypography.label,
                    color = if (active) Tokens.textPrimary else Tokens.textSecondary,
                    maxLines = 1
                )
                if (active && session.projectName.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(Tokens.space8))
                    Text(
                        text = session.projectName,
                        style = AgentTypography.monoMicro,
                        color = Tokens.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis,
                        modifier = Modifier.widthIn(max = 96.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            containerColor = Tokens.elevated
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.action_close_session),
                        style = AgentTypography.body,
                        color = Tokens.statusDead
                    )
                },
                onClick = {
                    showMenu = false
                    onClose()
                }
            )
        }
    }
}
