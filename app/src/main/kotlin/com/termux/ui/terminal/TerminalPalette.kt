package com.termux.ui.terminal

import androidx.compose.ui.graphics.toArgb
import com.termux.state.AccentPreset
import com.termux.state.TerminalScheme
import com.termux.terminal.TerminalColors
import com.termux.terminal.TextStyle
import com.termux.ui.theme.Tokens

object TerminalPalette {
    fun apply(
        colors: TerminalColors?,
        scheme: TerminalScheme,
        accent: AccentPreset
    ) {
        colors ?: return
        val palette = Tokens.terminalPalette(scheme)
        val accentColors = Tokens.accentColors(accent)
        for (i in 0 until 16) {
            val color = palette.ansi.getOrNull(i) ?: continue
            colors.mCurrentColors[i] = color.toArgb()
        }
        colors.mCurrentColors[TextStyle.COLOR_INDEX_BACKGROUND] = palette.background.toArgb()
        colors.mCurrentColors[TextStyle.COLOR_INDEX_FOREGROUND] = palette.foreground.toArgb()
        colors.mCurrentColors[TextStyle.COLOR_INDEX_CURSOR] = accentColors.primary.toArgb()
    }

    fun applyDefault(
        scheme: TerminalScheme = TerminalScheme.Obsidian,
        accent: AccentPreset = AccentPreset.Cobalt
    ) {
        val palette = Tokens.terminalPalette(scheme)
        val accentColors = Tokens.accentColors(accent)
        for (i in 0 until 16) {
            val color = palette.ansi.getOrNull(i) ?: continue
            TerminalColors.COLOR_SCHEME.mDefaultColors[i] = color.toArgb()
        }
        TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_BACKGROUND] = palette.background.toArgb()
        TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND] = palette.foreground.toArgb()
        TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR] = accentColors.primary.toArgb()
    }
}
