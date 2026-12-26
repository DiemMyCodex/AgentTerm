package com.termux.ui.actionbar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.SnippetItem
import com.termux.ui.icons.Lucide
import com.termux.ui.sheets.isAnimatorEnabled
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.MotionTokens
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.chromeBorder
import com.termux.ui.theme.glassChromeBar
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.pressSpringScale

@Composable
fun ActionTray(
    hasActiveSession: Boolean,
    snippets: List<SnippetItem>,
    onSendLeft: () -> Unit,
    onSendRight: () -> Unit,
    onSendUp: () -> Unit,
    onSendDown: () -> Unit,
    onSendShiftTab: () -> Unit,
    onSendHome: () -> Unit,
    onSendEnd: () -> Unit,
    onPaste: () -> Unit,
    onRunSnippet: (SnippetItem) -> Unit,
    onAddSnippet: (String, String) -> Unit,
    onDeleteSnippet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(density)
    val animate = remember(context) { isAnimatorEnabled(context) }
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    val travelPx = with(density) { 12.dp.toPx() }

    LaunchedEffect(Unit) {
        if (animate) {
            progress.animateTo(1f, tween(durationMillis = 140, easing = MotionTokens.easeOut))
        } else {
            progress.snapTo(1f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress.value
                translationY = (1f - progress.value) * travelPx
            }
            .glassChromeBar(glass)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (glass.isGlass) 1.dp else stroke)
                .background(glass.chromeBorder())
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Tokens.screenHorizontal, vertical = Tokens.space12),
            verticalArrangement = Arrangement.spacedBy(Tokens.space12)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Tokens.space8)
            ) {
                TrayKey(
                    icon = Lucide.ArrowLeft,
                    desc = stringResource(R.string.cd_arrow_left),
                    enabled = hasActiveSession,
                    onClick = onSendLeft,
                    modifier = Modifier.weight(1f)
                )
                TrayKey(
                    icon = Lucide.ArrowUp,
                    desc = stringResource(R.string.cd_arrow_up),
                    enabled = hasActiveSession,
                    onClick = onSendUp,
                    modifier = Modifier.weight(1f)
                )
                TrayKey(
                    icon = Lucide.ArrowDown,
                    desc = stringResource(R.string.cd_arrow_down),
                    enabled = hasActiveSession,
                    onClick = onSendDown,
                    modifier = Modifier.weight(1f)
                )
                TrayKey(
                    icon = Lucide.ArrowRight,
                    desc = stringResource(R.string.cd_arrow_right),
                    enabled = hasActiveSession,
                    onClick = onSendRight,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Tokens.space8)
            ) {
                TrayKey(
                    label = stringResource(R.string.action_shift_tab),
                    desc = stringResource(R.string.action_shift_tab),
                    enabled = hasActiveSession,
                    onClick = onSendShiftTab,
                    modifier = Modifier.weight(1f)
                )
                TrayKey(
                    label = stringResource(R.string.action_home),
                    desc = stringResource(R.string.action_home),
                    enabled = hasActiveSession,
                    onClick = onSendHome,
                    modifier = Modifier.weight(1f)
                )
                TrayKey(
                    label = stringResource(R.string.action_end),
                    desc = stringResource(R.string.action_end),
                    enabled = hasActiveSession,
                    onClick = onSendEnd,
                    modifier = Modifier.weight(1f)
                )
                TrayKey(
                    icon = Lucide.ClipboardPaste,
                    desc = stringResource(R.string.cd_paste),
                    enabled = hasActiveSession,
                    onClick = onPaste,
                    modifier = Modifier.weight(1f)
                )
            }
            SnippetsSection(
                snippets = snippets,
                enabled = hasActiveSession,
                onRunSnippet = onRunSnippet,
                onAddSnippet = onAddSnippet,
                onDeleteSnippet = onDeleteSnippet
            )
        }
    }
}

@Composable
private fun TrayKey(
    label: String? = null,
    icon: ImageVector? = null,
    desc: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val shape = RoundedCornerShape(glass.chipRadius())
    val src = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.actionKeyMin)
            .pressSpringScale(src, enabled = enabled)
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke)
            .semantics { contentDescription = desc }
            .clickable(enabled = enabled, interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Tokens.textPrimary else Tokens.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        } else if (label != null) {
            Text(
                text = label,
                style = AgentTypography.caption,
                color = if (enabled) Tokens.textPrimary else Tokens.textTertiary
            )
        }
    }
}
