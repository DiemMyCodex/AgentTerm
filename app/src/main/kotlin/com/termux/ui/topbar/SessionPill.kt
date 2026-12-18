package com.termux.ui.topbar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.termux.ui.theme.MotionTokens
import com.termux.ui.theme.breathingPulse
import com.termux.ui.theme.pressSpringScale
import com.termux.ui.theme.staggeredEntrance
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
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
import com.termux.ui.sheets.isAnimatorEnabled
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.pillRadius
import com.termux.ui.theme.topHighlight

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SessionPill(
    session: SessionUi,
    active: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 1
) {
    val context = LocalContext.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val view = LocalView.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    var showMenu by remember { mutableStateOf(false) }

    val agentLabel = when (session.agent) {
        Agent.OpenCode -> stringResource(R.string.agent_opencode)
        Agent.ClaudeCode -> stringResource(R.string.agent_claude_code)
        Agent.Agy -> stringResource(R.string.agent_agy)
        Agent.Codex -> stringResource(R.string.agent_codex)
        Agent.Shell -> stringResource(R.string.agent_shell)
    }

    val dotColor = when (session.pty) {
        PtyState.Alive -> Tokens.statusAlive
        is PtyState.Exited, is PtyState.SpawnFailed -> Tokens.statusDead
        PtyState.Starting -> Tokens.textTertiary
    }

    val colorSpec = if (animate) {
        tween<androidx.compose.ui.graphics.Color>(durationMillis = 120, easing = FastOutSlowInEasing)
    } else {
        snap()
    }
    val inactiveRim = if (glass.isGlass) Tokens.glassThinRim else Tokens.hairline
    val activeBg = if (glass.isGlass) Tokens.glassPressedOverlay.compositeOver(Tokens.glassThinFill) else Tokens.elevated
    val inactiveBg = if (glass.isGlass) Tokens.glassThinFill else Tokens.surface
    val borderColor by animateColorAsState(
        targetValue = if (active) Tokens.accentBorder else inactiveRim,
        animationSpec = colorSpec,
        label = "pillBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) activeBg else inactiveBg,
        animationSpec = colorSpec,
        label = "pillBg"
    )

    val shape = RoundedCornerShape(glass.pillRadius())
    val borderWidth = if (active || glass.isGlass) 1.dp else stroke

    val interactionSource = remember { MutableInteractionSource() }
    val selectScale by animateFloatAsState(
        targetValue = if (active) 1f else 0.96f,
        animationSpec = if (animate) MotionTokens.snappySpring() else snap(),
        label = "pillSelectScale"
    )
    val shouldPulse = (session.pty is PtyState.Starting) || (session.pty is PtyState.Alive && active)

    Box(modifier = modifier.staggeredEntrance(index = 0, key = session.id)) {
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = Tokens.touchTargetMin)
                .pressSpringScale(interactionSource)
                .graphicsLayer {
                    scaleX = selectScale
                    scaleY = selectScale
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onSelect,
                    onLongClick = {
                        HapticCompat.longPress(view)
                        showMenu = true
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            val pillMod = Modifier
                .height(Tokens.pillHeight)
                .widthIn(max = if (active) 184.dp else 140.dp)
                .clip(shape)
                .background(bgColor)
                .border(width = borderWidth, color = borderColor, shape = shape)
                .let { if (glass.isGlass) it.topHighlight(Tokens.glassThinHighlight) else it }
                .padding(horizontal = Tokens.space12)
            Row(
                modifier = pillMod,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(Tokens.ptyDotSize)
                        .breathingPulse(active = shouldPulse)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(Tokens.space8))
                Text(
                    text = if (active) agentLabel else "$agentLabel $index",
                    style = if (active) {
                        AgentTypography.label
                    } else {
                        AgentTypography.label.copy(fontFeatureSettings = "tnum")
                    },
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
            containerColor = if (glass.isGlass) Tokens.glassThickFillFallback else Tokens.elevated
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
