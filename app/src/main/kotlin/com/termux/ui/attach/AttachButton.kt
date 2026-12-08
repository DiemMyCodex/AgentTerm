package com.termux.ui.attach

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface

@Composable
fun AttachButton(
    enabled: Boolean,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onPasteImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(density)
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var menuOpen by remember { mutableStateOf(false) }

    val description = stringResource(R.string.cd_attach_menu)
    val shape = RoundedCornerShape(glass.chipRadius())

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.touchTargetMin)
            .alpha(if (enabled) 1f else Tokens.DISABLED_ALPHA)
            .semantics {
                contentDescription = description
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                HapticCompat.tap(view)
                menuOpen = true
            },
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
                imageVector = Lucide.Paperclip,
                contentDescription = null,
                tint = if (isPressed && enabled) Tokens.textPrimary else Tokens.textSecondary,
                modifier = Modifier.size(Tokens.iconSize)
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            AttachMenuItem(stringResource(R.string.attach_pick_image)) {
                menuOpen = false
                onPickImage()
            }
            AttachMenuItem(stringResource(R.string.attach_pick_file)) {
                menuOpen = false
                onPickFile()
            }
            AttachMenuItem(stringResource(R.string.attach_paste_image)) {
                menuOpen = false
                onPasteImage()
            }
        }
    }
}

@Composable
private fun AttachMenuItem(label: String, onClick: () -> Unit) {
    val view = LocalView.current
    DropdownMenuItem(
        text = { Text(label, maxLines = 1) },
        onClick = {
            HapticCompat.tap(view)
            onClick()
        }
    )
}
