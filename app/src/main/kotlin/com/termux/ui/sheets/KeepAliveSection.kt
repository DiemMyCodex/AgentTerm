package com.termux.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.termux.R
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.breathingPulse
import com.termux.ui.theme.cardRadius
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.pressSpringScale

@Composable
fun KeepAliveSection(
    keepAliveEnabled: Boolean,
    wakeLockHeld: Boolean,
    batteryUnrestricted: Boolean,
    onToggleKeepAlive: () -> Unit,
    onFixBattery: () -> Unit,
    onOpenNetworkSettings: () -> Unit
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val cardShape = RoundedCornerShape(glass.cardRadius())
    val chipShape = RoundedCornerShape(glass.chipRadius())
    val statusColor = when {
        !keepAliveEnabled -> Tokens.textTertiary
        !batteryUnrestricted -> Tokens.statusWarn
        wakeLockHeld -> Tokens.statusAlive
        else -> Tokens.accent
    }
    val statusText = when {
        !keepAliveEnabled -> stringResource(R.string.keep_alive_disabled)
        wakeLockHeld -> stringResource(R.string.keep_alive_active)
        else -> stringResource(R.string.keep_alive_standby)
    }

    Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
        Text(
            text = stringResource(R.string.keep_alive_section),
            style = AgentTypography.caption,
            color = Tokens.textTertiary
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassThinSurface(glass = glass, shape = cardShape, solidStroke = stroke)
                .padding(Tokens.space12),
            verticalArrangement = Arrangement.spacedBy(Tokens.space8)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(Tokens.ptyDotSize)
                        .breathingPulse(active = wakeLockHeld && keepAliveEnabled)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(Tokens.space8))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = statusText, style = AgentTypography.label, color = Tokens.textPrimary)
                    Text(
                        text = stringResource(
                            if (batteryUnrestricted) R.string.keep_alive_battery_ok
                            else R.string.keep_alive_battery_restricted
                        ),
                        style = AgentTypography.caption,
                        color = if (batteryUnrestricted) Tokens.textSecondary else Tokens.statusWarn
                    )
                }
                val toggleSrc = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.actionKeyMin)
                        .pressSpringScale(toggleSrc)
                        .glassThinSurface(
                            glass = glass,
                            shape = chipShape,
                            solidStroke = stroke,
                            selected = keepAliveEnabled
                        )
                        .clickable(
                            interactionSource = toggleSrc,
                            indication = null,
                            role = Role.Switch,
                            onClick = onToggleKeepAlive
                        )
                        .padding(horizontal = Tokens.space12),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(
                            if (keepAliveEnabled) R.string.keep_alive_on else R.string.keep_alive_off
                        ),
                        style = AgentTypography.caption,
                        color = if (keepAliveEnabled) Tokens.textPrimary else Tokens.textSecondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                if (!batteryUnrestricted) {
                    KeepAliveActionChip(
                        label = stringResource(R.string.keep_alive_fix_battery),
                        highlight = true,
                        onClick = onFixBattery,
                        modifier = Modifier.weight(1f)
                    )
                }
                KeepAliveActionChip(
                    label = stringResource(R.string.keep_alive_network_settings),
                    highlight = false,
                    onClick = onOpenNetworkSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KeepAliveActionChip(
    label: String,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val chipShape = RoundedCornerShape(glass.chipRadius())
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Tokens.actionKeyMin)
            .pressSpringScale(source)
            .glassThinSurface(glass = glass, shape = chipShape, solidStroke = stroke, selected = highlight)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Tokens.space8),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = AgentTypography.caption,
            color = if (highlight) Tokens.statusWarn else Tokens.textSecondary
        )
    }
}
