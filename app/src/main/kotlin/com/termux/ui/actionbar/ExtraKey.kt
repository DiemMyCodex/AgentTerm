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
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface

@Composable
fun ExtraKey(
    label: String? = null,
    icon: ImageVector? = null,
    description: String,
    enabled: Boolean,
    repeatable: Boolean = false,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(density)
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val repeater = remember(scope) { KeyRepeatController(scope) }
    var isPressed by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(glass.chipRadius())

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.touchTargetMin)
            .semantics {
                role = Role.Button
                contentDescription = description
            }
            .alpha(if (enabled) 1f else Tokens.DISABLED_ALPHA)
            .pointerInput(enabled, repeatable, onAction) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        HapticCompat.tap(view)
                        if (repeatable) {
                            repeater.start(onAction)
                        }
                        try {
                            val released = tryAwaitRelease()
                            if (released && !repeatable) {
                                onAction()
                            }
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
                .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke, pressed = isPressed),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isPressed) Tokens.textPrimary else Tokens.textSecondary,
                    modifier = Modifier.size(Tokens.iconSize)
                )
            } else if (label != null) {
                Text(
                    text = label,
                    style = AgentTypography.label,
                    color = if (isPressed) Tokens.textPrimary else Tokens.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
