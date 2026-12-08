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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.AttachKind
import com.termux.state.CtrlMode
import com.termux.ui.attach.AttachButton
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chromeBorder
import com.termux.ui.theme.glassChromeBar

private data class KeySpec(
    val id: String,
    val label: String? = null,
    val icon: ImageVector? = null,
    val description: String,
    val onAction: () -> Unit,
    val onLongPressAction: (() -> Unit)? = null,
    val holdHint: String? = null,
    val isCtrl: Boolean = false
)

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
    onSendLeft: () -> Unit = {},
    onSendRight: () -> Unit = {},
    onSendSlash: () -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier,
    ctrlMode: CtrlMode = CtrlMode.Off,
    onCtrlTap: () -> Unit = {},
    onCtrlLongPress: () -> Unit = {}
) {
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(density)
    val fontScale = density.fontScale

    val escLabel = stringResource(R.string.action_esc)
    val tabLabel = stringResource(R.string.action_tab)
    val ctrlLabel = stringResource(R.string.action_ctrl)
    val ctrlCLabel = stringResource(R.string.action_ctrl_c)
    val slashLabel = stringResource(R.string.action_slash)
    val leftHint = stringResource(R.string.hold_hint_left)
    val rightHint = stringResource(R.string.hold_hint_right)
    val keys = listOf(
        KeySpec("esc", label = escLabel, description = escLabel, onAction = onSendEscape),
        KeySpec("tab", label = tabLabel, description = tabLabel, onAction = onSendTab),
        KeySpec(
            "ctrl",
            label = ctrlLabel,
            description = stringResource(R.string.cd_ctrl),
            onAction = onCtrlTap,
            onLongPressAction = onCtrlLongPress,
            isCtrl = true
        ),
        KeySpec("ctrl_c", label = ctrlCLabel, description = ctrlCLabel, onAction = onSendCtrlC),
        KeySpec(
            "up",
            icon = Lucide.ArrowUp,
            description = stringResource(R.string.cd_arrow_up),
            onAction = onSendUp,
            onLongPressAction = onSendLeft,
            holdHint = leftHint
        ),
        KeySpec(
            "down",
            icon = Lucide.ArrowDown,
            description = stringResource(R.string.cd_arrow_down),
            onAction = onSendDown,
            onLongPressAction = onSendRight,
            holdHint = rightHint
        ),
        KeySpec("slash", label = slashLabel, description = slashLabel, onAction = onSendSlash),
        KeySpec("paste", icon = Lucide.ClipboardPaste, description = stringResource(R.string.cd_paste), onAction = onPaste)
    )
    val fitWidth = Tokens.actionKeyMin * (keys.size + 1) + Tokens.space4 * 2

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassChromeBar(glass)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (glass.isGlass) 1.dp else stroke)
                .background(glass.chromeBorder())
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(Tokens.actionBarHeight),
            contentAlignment = Alignment.Center
        ) {
            val useScrollable = maxWidth < fitWidth || fontScale > 1.15f
            if (useScrollable) {
                val keyModifier = Modifier.width(Tokens.actionKeyMin)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agent_action_bar_scroll")
                        .rightEdgeFade(),
                    contentPadding = PaddingValues(horizontal = Tokens.space4),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "attach") {
                        AttachButton(
                            mode = attachMode,
                            enabled = hasActiveSession,
                            onClick = onAttachClick,
                            onLongPress = onAttachToggleMode,
                            modifier = keyModifier
                        )
                    }
                    items(keys, key = { it.id }) { spec ->
                        ExtraKey(
                            label = spec.label,
                            icon = spec.icon,
                            description = spec.description,
                            enabled = hasActiveSession,
                            onAction = spec.onAction,
                            onLongPressAction = spec.onLongPressAction,
                            holdHint = spec.holdHint,
                            emphasis = emphasisFor(spec, ctrlMode),
                            modifier = keyModifier
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Tokens.space4),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AttachButton(
                        mode = attachMode,
                        enabled = hasActiveSession,
                        onClick = onAttachClick,
                        onLongPress = onAttachToggleMode,
                        modifier = Modifier.weight(1f)
                    )
                    keys.forEach { spec ->
                        ExtraKey(
                            label = spec.label,
                            icon = spec.icon,
                            description = spec.description,
                            enabled = hasActiveSession,
                            onAction = spec.onAction,
                            onLongPressAction = spec.onLongPressAction,
                            holdHint = spec.holdHint,
                            emphasis = emphasisFor(spec, ctrlMode),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

private fun emphasisFor(spec: KeySpec, ctrlMode: CtrlMode): KeyEmphasis = when {
    !spec.isCtrl -> KeyEmphasis.None
    ctrlMode == CtrlMode.Once -> KeyEmphasis.Latched
    ctrlMode == CtrlMode.Locked -> KeyEmphasis.Locked
    else -> KeyEmphasis.None
}

private fun Modifier.rightEdgeFade(): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fadeWidth = 16.dp.toPx().coerceAtMost(size.width)
        val steps = 8
        val stepW = fadeWidth / steps
        val startX = size.width - fadeWidth
        for (i in 0 until steps) {
            val alpha = 1f - ((i + 1f) / steps.toFloat())
            drawRect(
                color = Color.Black.copy(alpha = alpha),
                topLeft = Offset(startX + i * stepW, 0f),
                size = Size(stepW + 1f, size.height),
                blendMode = BlendMode.DstIn
            )
        }
    }
