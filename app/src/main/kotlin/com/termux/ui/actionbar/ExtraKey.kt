package com.termux.ui.actionbar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface

enum class KeyEmphasis { None, Latched, Locked }

@Composable
fun ExtraKey(
    label: String? = null,
    icon: ImageVector? = null,
    description: String,
    enabled: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPressAction: (() -> Unit)? = null,
    holdHint: String? = null,
    emphasis: KeyEmphasis = KeyEmphasis.None
) {
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(density)
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val repeater = remember(scope) { KeyRepeatController(scope) }
    val currentOnAction by rememberUpdatedState(onAction)
    val currentOnLongPress by rememberUpdatedState(onLongPressAction)
    var isPressed by remember { mutableStateOf(false) }
    var longPressFired by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(glass.chipRadius())
    val textColor = when {
        emphasis == KeyEmphasis.Latched -> Tokens.onAccent
        emphasis == KeyEmphasis.Locked -> Tokens.accent
        isPressed -> Tokens.textPrimary
        else -> Tokens.textSecondary
    }
    val emphasisModifier = when (emphasis) {
        KeyEmphasis.Latched -> Modifier.clip(shape).background(Tokens.accent)
        KeyEmphasis.Locked -> Modifier
            .clip(shape)
            .background(if (glass.isGlass) Tokens.glassThinFill else Tokens.elevated)
            .border(width = 1.5.dp, color = Tokens.accentBorder, shape = shape)
        KeyEmphasis.None -> Modifier.glassThinSurface(
            glass = glass,
            shape = shape,
            solidStroke = stroke,
            pressed = isPressed
        )
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.touchTargetMin)
            .semantics {
                role = Role.Button
                contentDescription = description
            }
            .alpha(if (enabled) 1f else Tokens.DISABLED_ALPHA)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        longPressFired = false
                        HapticCompat.tap(view)
                        if (currentOnLongPress != null) {
                            repeater.startDeferred {
                                longPressFired = true
                                currentOnLongPress?.invoke()
                            }
                        }
                        try {
                            val released = tryAwaitRelease()
                            if (released && !longPressFired) currentOnAction()
                        } finally {
                            repeater.stop()
                            isPressed = false
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .height(Tokens.actionKeyHeight)
                .graphicsLayer {
                    val scale = if (isPressed) Tokens.PRESS_SCALE else 1f
                    scaleX = scale
                    scaleY = scale
                }
                .then(emphasisModifier),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(Tokens.iconSize)
                )
            } else if (label != null) {
                Text(
                    text = label,
                    style = AgentTypography.label,
                    color = textColor,
                    maxLines = 1
                )
            }
            if (holdHint != null) {
                Text(
                    text = holdHint,
                    fontSize = 9.sp,
                    lineHeight = 9.sp,
                    color = if (isPressed) Tokens.textPrimary else Tokens.textTertiary,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 4.dp, bottom = 1.dp)
                )
            }
        }
    }
}
