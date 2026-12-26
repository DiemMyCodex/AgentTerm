package com.termux.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.AccentPreset
import com.termux.state.TerminalScheme
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.pressSpringScale

@Composable
fun AccentPresetRow(
    selected: AccentPreset,
    stroke: Dp,
    onSelect: (AccentPreset) -> Unit
) {
    val glass = LocalGlassTheme.current
    val chipShape = RoundedCornerShape(glass.chipRadius())
    Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
        Text(
            text = stringResource(R.string.settings_accent_section),
            style = AgentTypography.caption,
            color = Tokens.textTertiary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
            AccentPreset.entries.forEach { preset ->
                val isSelected = selected == preset
                val swatchColor = Tokens.accentColors(preset).primary
                val src = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = Tokens.actionKeyMin)
                        .pressSpringScale(src)
                        .glassThinSurface(glass = glass, shape = chipShape, solidStroke = stroke, selected = isSelected)
                        .clickable(
                            interactionSource = src,
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(preset) }
                        )
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(swatchColor))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = preset.label,
                        style = AgentTypography.caption,
                        color = if (isSelected) Tokens.textPrimary else Tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SchemeCard(
    scheme: TerminalScheme,
    selected: Boolean,
    stroke: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTheme.current
    val palette = Tokens.terminalPalette(scheme)
    val shape = RoundedCornerShape(glass.chipRadius())
    val src = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .pressSpringScale(src)
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke, selected = selected)
            .clickable(interactionSource = src, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(Tokens.space8),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = scheme.label,
                style = AgentTypography.caption,
                color = if (selected) Tokens.textPrimary else Tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (selected) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = glass.accent.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(palette.background)
                .border(0.5.dp, Tokens.hairline, RoundedCornerShape(4.dp))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(1, 2, 3, 4, 5, 6).forEach { idx ->
                val c = palette.ansi.getOrNull(idx) ?: palette.foreground
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(c))
            }
        }
    }
}

@Composable
fun <T> SettingsChipRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val chipShape = RoundedCornerShape(glass.chipRadius())
    Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
        Text(text = title, style = AgentTypography.caption, color = Tokens.textTertiary)
        Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
            options.forEach { (value, label) ->
                val isSelected = selected == value
                val src = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = Tokens.actionKeyMin)
                        .pressSpringScale(src)
                        .glassThinSurface(glass = glass, shape = chipShape, solidStroke = stroke, selected = isSelected)
                        .clickable(
                            interactionSource = src,
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(value) }
                        )
                        .padding(horizontal = Tokens.space8),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = AgentTypography.label,
                        color = if (isSelected) Tokens.textPrimary else Tokens.textSecondary
                    )
                }
            }
        }
    }
}
