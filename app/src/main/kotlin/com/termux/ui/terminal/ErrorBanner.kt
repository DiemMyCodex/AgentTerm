package com.termux.ui.terminal

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.Agent
import com.termux.state.BannerState
import com.termux.state.PtyState
import com.termux.ui.icons.Lucide
import com.termux.ui.sheets.isAnimatorEnabled
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chromeBorder
import com.termux.ui.theme.chromeFill
import com.termux.ui.theme.pressSpringScale
import kotlinx.coroutines.delay

@Composable
fun ErrorBanner(
    ptyState: PtyState,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCleanExit = ptyState is PtyState.Exited && ptyState.code == 0
    val dotColor = if (isCleanExit) Tokens.textTertiary else Tokens.statusDead
    val message = when (ptyState) {
        is PtyState.Exited -> {
            if (ptyState.code == 0) stringResource(R.string.exited_clean)
            else stringResource(R.string.exited_with_code, ptyState.code)
        }
        is PtyState.SpawnFailed -> stringResource(R.string.spawn_failed, ptyState.reason)
        else -> ""
    }

    BannerContainer(
        dotColor = dotColor,
        message = message,
        actionText = stringResource(R.string.action_restart),
        onAction = onRestart,
        onDismiss = null,
        modifier = modifier
    )
}

@Composable
fun ActionStatusBanner(
    banner: BannerState,
    onGrantStorage: () -> Unit,
    onFixBattery: () -> Unit,
    onCopyInstallCommand: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var copied by remember(banner) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500L)
            copied = false
        }
    }

    when (banner) {
        is BannerState.StorageNeeded -> {
            BannerContainer(
                dotColor = Tokens.statusDead,
                message = stringResource(R.string.banner_storage_needed),
                actionText = stringResource(R.string.action_grant),
                onAction = onGrantStorage,
                onDismiss = onDismiss,
                modifier = modifier
            )
        }
        is BannerState.AgentMissing -> {
            val agentName = when (banner.agent) {
                Agent.OpenCode -> stringResource(R.string.agent_opencode)
                Agent.ClaudeCode -> stringResource(R.string.agent_claude_code)
                Agent.Agy -> stringResource(R.string.agent_agy)
                Agent.Shell -> stringResource(R.string.agent_shell)
            }
            BannerContainer(
                dotColor = Tokens.statusDead,
                message = stringResource(R.string.banner_agent_missing, agentName),
                actionText = if (copied) stringResource(R.string.action_copied)
                else stringResource(R.string.action_copy_install),
                onAction = {
                    onCopyInstallCommand(banner.installCommand)
                    copied = true
                },
                onDismiss = onDismiss,
                modifier = modifier
            )
        }
        BannerState.BatteryUnrestrictedNeeded -> {
            BannerContainer(
                dotColor = Tokens.statusWarn,
                message = stringResource(R.string.banner_battery_unrestricted),
                actionText = stringResource(R.string.action_fix),
                onAction = onFixBattery,
                onDismiss = onDismiss,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun BannerContainer(
    dotColor: Color,
    message: String,
    actionText: String,
    onAction: () -> Unit,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalGlassTheme.current
    val density = LocalDensity.current
    val stroke = Tokens.hairlineWidth(density)
    val animate = remember(context) { isAnimatorEnabled(context) }
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    val offsetPx = with(density) { (-8).dp.toPx() }

    LaunchedEffect(message) {
        if (animate) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Tokens.bannerHeight)
            .graphicsLayer {
                alpha = progress.value
                translationY = (1f - progress.value) * offsetPx
            }
            .background(if (glass.isGlass) glass.chromeFill() else Tokens.elevated)
            .border(width = if (glass.isGlass) 1.dp else stroke, color = glass.chromeBorder())
            .padding(start = Tokens.screenHorizontal, end = Tokens.space4),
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
            text = message,
            style = AgentTypography.label,
            color = Tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        val actionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .height(Tokens.touchTargetMin)
                .pressSpringScale(actionSource)
                .clickable(
                    interactionSource = actionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onAction
                )
                .padding(horizontal = Tokens.space8),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = actionText,
                style = AgentTypography.label,
                color = Tokens.accent
            )
        }
        if (onDismiss != null) {
            val dismissSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(Tokens.actionKeyMin)
                    .pressSpringScale(dismissSource)
                    .clickable(
                        interactionSource = dismissSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = null,
                    tint = Tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
