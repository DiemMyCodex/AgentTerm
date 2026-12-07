package com.termux.ui.terminal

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.termux.R
import com.termux.state.PtyState
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.Tokens

@Composable
fun ErrorBanner(
    ptyState: PtyState,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val stroke = Tokens.hairlineWidth(density)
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Tokens.bannerHeight)
            .background(Tokens.elevated)
            .border(width = stroke, color = Tokens.hairline)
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
        Box(
            modifier = Modifier
                .height(Tokens.touchTargetMin)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onRestart
                )
                .padding(horizontal = Tokens.space12),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.action_restart),
                style = AgentTypography.label,
                color = Tokens.accent
            )
        }
    }
}
