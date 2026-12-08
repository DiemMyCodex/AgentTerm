package com.termux.ui.terminal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.ui.icons.Lucide
import com.termux.ui.sheets.AppleEaseOut
import com.termux.ui.sheets.isAnimatorEnabled
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.breathingPulse
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.launchFill
import com.termux.ui.theme.staggeredEntrance
import com.termux.ui.theme.topHighlight

@Composable
fun EmptyState(
    onLaunchAgent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) Tokens.PRESS_SCALE else 1f,
        animationSpec = if (animate) tween(90, easing = AppleEaseOut) else snap(),
        label = "emptyBtnScale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Tokens.space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Lucide.Terminal,
            contentDescription = null,
            tint = Tokens.textTertiary,
            modifier = Modifier
                .size(40.dp)
                .staggeredEntrance(index = 0, key = Unit)
                .breathingPulse(active = true, minAlpha = 0.65f, maxScale = 1.06f)
        )
        Spacer(modifier = Modifier.height(Tokens.space12))
        Text(
            text = stringResource(R.string.empty_title),
            style = AgentTypography.title,
            color = Tokens.textPrimary,
            modifier = Modifier.staggeredEntrance(index = 1, key = Unit)
        )
        Spacer(modifier = Modifier.height(Tokens.space4))
        Text(
            text = stringResource(R.string.empty_subtitle),
            style = AgentTypography.body,
            color = Tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.staggeredEntrance(index = 2, key = Unit)
        )
        Spacer(modifier = Modifier.height(Tokens.space20))
        val glass = LocalGlassTheme.current
        val btnShape = RoundedCornerShape(glass.chipRadius())
        Box(
            modifier = Modifier
                .height(Tokens.touchTargetMin)
                .staggeredEntrance(index = 3, key = Unit)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(btnShape)
                .background(glass.launchFill())
                .let { if (glass.isGlass) it.topHighlight(Tokens.glassThinHighlight) else it }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onLaunchAgent
                )
                .padding(horizontal = Tokens.space20),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.action_launch_agent),
                style = AgentTypography.label,
                color = Tokens.onAccent
            )
        }
    }
}
