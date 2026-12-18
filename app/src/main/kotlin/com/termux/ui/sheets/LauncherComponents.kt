package com.termux.ui.sheets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.Agent
import com.termux.state.VaultProfileUi
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.MotionTokens
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.cardRadius
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.pressSpringScale

@Composable
fun AgentOptionRow(
    agent: Agent,
    selected: Boolean,
    stroke: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalGlassTheme.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    val shape = RoundedCornerShape(glass.cardRadius())
    val title = when (agent) {
        Agent.OpenCode -> stringResource(R.string.agent_opencode)
        Agent.ClaudeCode -> stringResource(R.string.agent_claude_code)
        Agent.Agy -> stringResource(R.string.agent_agy)
        Agent.Codex -> stringResource(R.string.agent_codex)
        Agent.Shell -> stringResource(R.string.agent_shell)
    }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) Tokens.PRESS_SCALE else 1f,
        animationSpec = if (animate) tween(90, easing = AppleEaseOut) else snap(),
        label = "agentRowScale"
    )

    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (animate) MotionTokens.snappySpring() else snap(),
        label = "agentCheckScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke, pressed = pressed, selected = selected)
            .clickable(interactionSource = source, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Tokens.space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Lucide.Terminal,
            contentDescription = null,
            tint = if (selected) Tokens.textPrimary else Tokens.textSecondary,
            modifier = Modifier.size(Tokens.iconSize)
        )
        Spacer(modifier = Modifier.width(Tokens.space12))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = AgentTypography.body, color = Tokens.textPrimary)
            Text(text = agent.command, style = AgentTypography.monoSmall, color = Tokens.textTertiary)
        }
        if (selected || checkScale > 0.02f) {
            Icon(
                imageVector = Lucide.Check,
                contentDescription = null,
                tint = Tokens.accent,
                modifier = Modifier
                    .size(Tokens.iconSize)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                        alpha = checkScale.coerceIn(0f, 1f)
                    }
            )
        }
    }
}

@Composable
fun PickerRow(
    text: String,
    textStyle: TextStyle,
    stroke: Dp,
    trailingDescription: String?,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalGlassTheme.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    val shape = RoundedCornerShape(glass.chipRadius())
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) Tokens.PRESS_SCALE else 1f,
        animationSpec = if (animate) tween(90, easing = AppleEaseOut) else snap(),
        label = "pickerRowScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(Tokens.touchTargetMin)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke, pressed = pressed)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Tokens.space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = textStyle,
            color = Tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(Tokens.space8))
        Icon(
            imageVector = Lucide.ChevronRight,
            contentDescription = trailingDescription,
            tint = Tokens.textSecondary,
            modifier = Modifier.size(Tokens.iconSize)
        )
    }
}

@Composable
fun InlineProfileList(
    noneLabel: String,
    profiles: List<VaultProfileUi>,
    selectedId: String?,
    stroke: Dp,
    onSelect: (VaultProfileUi?) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    val offsetPx = with(density) { (-6).dp.toPx() }
    LaunchedEffect(Unit) {
        if (animate) {
            progress.animateTo(1f, tween(durationMillis = 160, easing = AppleEaseOut))
        } else {
            progress.snapTo(1f)
        }
    }

    val glass = LocalGlassTheme.current
    val shape = RoundedCornerShape(glass.chipRadius())
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress.value
                translationY = (1f - progress.value) * offsetPx
            }
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke)
    ) {
        ProfileInlineRow(label = noneLabel, selected = selectedId == null) { onSelect(null) }
        profiles.forEach { profile ->
            ProfileInlineRow(label = profile.name, selected = selectedId == profile.id) { onSelect(profile) }
        }
    }
}

@Composable
private fun ProfileInlineRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Tokens.actionKeyMin)
            .pressSpringScale(source)
            .clickable(interactionSource = source, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Tokens.space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = AgentTypography.body,
            color = if (selected) Tokens.textPrimary else Tokens.textSecondary,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Lucide.Check,
                contentDescription = null,
                tint = Tokens.accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
