package com.termux.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.termux.BuildConfig
import com.termux.R
import com.termux.state.AccentPreset
import com.termux.state.GlassMode
import com.termux.state.GlassSettingsStore
import com.termux.state.TerminalScheme
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.cardRadius
import com.termux.ui.theme.glassThinSurface
import kotlin.math.roundToInt

@Composable
fun SettingsSheet(
    glassMode: GlassMode,
    accentPreset: AccentPreset,
    terminalScheme: TerminalScheme,
    fontSizeSp: Int,
    keepAliveEnabled: Boolean,
    wakeLockHeld: Boolean,
    batteryUnrestricted: Boolean,
    vaultProfileCount: Int,
    onSelectGlassMode: (GlassMode) -> Unit,
    onSelectAccentPreset: (AccentPreset) -> Unit,
    onSelectTerminalScheme: (TerminalScheme) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onToggleKeepAlive: () -> Unit,
    onFixBattery: () -> Unit,
    onOpenAppNetworkSettings: () -> Unit,
    onOpenVault: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val cardShape = RoundedCornerShape(glass.cardRadius())

    SheetScaffold(onDismiss = onDismiss) { _ ->
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Tokens.space12)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = AgentTypography.title,
                color = Tokens.textPrimary
            )

            PickerRow(
                text = if (vaultProfileCount > 0) {
                    stringResource(R.string.settings_vault_row_count, vaultProfileCount)
                } else {
                    stringResource(R.string.vault_title)
                },
                textStyle = AgentTypography.body,
                stroke = stroke,
                trailingDescription = stringResource(R.string.cd_open_vault),
                onClick = onOpenVault
            )

            SettingsChipRow(
                title = stringResource(R.string.vault_glass_section),
                options = listOf(
                    GlassMode.On to stringResource(R.string.glass_on),
                    GlassMode.Reduced to stringResource(R.string.glass_reduced),
                    GlassMode.Off to stringResource(R.string.glass_off)
                ),
                selected = glassMode,
                onSelect = onSelectGlassMode
            )

            AccentPresetRow(selected = accentPreset, stroke = stroke, onSelect = onSelectAccentPreset)

            Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                Text(
                    text = stringResource(R.string.settings_terminal_theme_section),
                    style = AgentTypography.caption,
                    color = Tokens.textTertiary
                )
                TerminalScheme.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                        pair.forEach { scheme ->
                            SchemeCard(
                                scheme = scheme,
                                selected = terminalScheme == scheme,
                                stroke = stroke,
                                onClick = { onSelectTerminalScheme(scheme) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassThinSurface(glass = glass, shape = cardShape, solidStroke = stroke)
                    .padding(horizontal = Tokens.space12, vertical = Tokens.space8),
                verticalArrangement = Arrangement.spacedBy(Tokens.space4)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = stringResource(R.string.settings_font_size), style = AgentTypography.label)
                    Text(text = "${fontSizeSp}sp", style = AgentTypography.monoSmall, color = glass.accent.primary)
                }
                Slider(
                    value = fontSizeSp.toFloat(),
                    onValueChange = { onFontSizeChange(it.roundToInt()) },
                    valueRange = GlassSettingsStore.MIN_FONT_SP.toFloat()..GlassSettingsStore.MAX_FONT_SP.toFloat(),
                    steps = GlassSettingsStore.MAX_FONT_SP - GlassSettingsStore.MIN_FONT_SP - 1,
                    colors = SliderDefaults.colors(
                        thumbColor = glass.accent.primary,
                        activeTrackColor = glass.accent.primary,
                        inactiveTrackColor = Tokens.hairline
                    )
                )
            }

            KeepAliveSection(
                keepAliveEnabled = keepAliveEnabled,
                wakeLockHeld = wakeLockHeld,
                batteryUnrestricted = batteryUnrestricted,
                onToggleKeepAlive = onToggleKeepAlive,
                onFixBattery = onFixBattery,
                onOpenNetworkSettings = onOpenAppNetworkSettings
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassThinSurface(glass = glass, shape = cardShape, solidStroke = stroke)
                    .padding(Tokens.space12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = stringResource(R.string.application_name), style = AgentTypography.label)
                    Text(
                        text = stringResource(R.string.settings_about_sub),
                        style = AgentTypography.caption,
                        color = Tokens.textTertiary
                    )
                }
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = AgentTypography.monoSmall,
                    color = Tokens.textSecondary
                )
            }
        }
    }
}
