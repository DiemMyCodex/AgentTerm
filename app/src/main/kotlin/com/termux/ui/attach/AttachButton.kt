package com.termux.ui.attach

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.AttachKind
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AttachButton(
    mode: AttachKind,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(density)
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val icon = if (mode == AttachKind.Image) Lucide.Image else Lucide.Paperclip
    val description = stringResource(
        if (mode == AttachKind.Image) R.string.cd_attach_image else R.string.cd_attach_file
    )
    val shape = RoundedCornerShape(glass.chipRadius())

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.touchTargetMin)
            .alpha(if (enabled) 1f else Tokens.DISABLED_ALPHA)
            .semantics {
                contentDescription = description
            }
            .combinedClickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    HapticCompat.tap(view)
                    onClick()
                },
                onLongClick = {
                    HapticCompat.longPress(view)
                    onLongPress()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .height(Tokens.actionKeyHeight)
                .graphicsLayer {
                    val scale = if (isPressed && enabled) Tokens.PRESS_SCALE else 1f
                    scaleX = scale
                    scaleY = scale
                }
                .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke, pressed = isPressed && enabled),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPressed && enabled) Tokens.textPrimary else Tokens.textSecondary,
                modifier = Modifier.size(Tokens.iconSize)
            )
        }
    }
}
