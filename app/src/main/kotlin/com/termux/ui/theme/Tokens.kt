package com.termux.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.termux.state.AccentPreset
import com.termux.state.Agent
import com.termux.state.TerminalScheme

@Immutable
data class AccentColors(
    val primary: Color,
    val border: Color,
    val onAccent: Color,
    val softFill: Color,
    val launchFill: Color
)

@Immutable
data class TerminalPaletteColors(
    val background: Color,
    val foreground: Color,
    val ansi: List<Color>
)

/** Locked design tokens for AgentTerm. All UI colors must originate here. */
@Immutable
object Tokens {
    val canvas = Color(0xFF0A0B0E)
    val surface = Color(0xFF12141A)
    val elevated = Color(0xFF1B1E26)
    val pressed = Color(0xFF242833)

    val hairline = Color(0x14FFFFFF)
    val hairlineSheet = Color(0x1AFFFFFF)
    val handle = Color(0x33FFFFFF)

    val textPrimary = Color(0xFFECEEF2)
    val textSecondary = Color(0xFFAEB4C2)
    val textTertiary = Color(0xFF868CA0)

    val accent = Color(0xFF6E9BFF)
    val accentBorder = Color(0x996E9BFF)
    val onAccent = Color(0xFF0A0B0E)

    val statusAlive = Color(0xFF3DD68C)
    val statusWarn = Color(0xFFFFB454)
    val statusDead = Color(0xFFFF6B6B)
    val statusDeadBorder = Color(0x80FF6B6B)

    val scrim = Color(0x7A000000)

    val backdropBase = Color(0xFF070B14)
    val backdropBlobBlue = Color(0x592F5BFF)
    val backdropBlobCyan = Color(0x334CC3FF)
    val backdropBlobViolet = Color(0x2E6B4DFF)

    val backdropBlobEmerald = Color(0x4710B981)
    val backdropBlobAmber = Color(0x47F59E0B)
    val backdropBlobRose = Color(0x47F43F5E)

    val glassThinFill = Color(0x12FFFFFF)
    val glassThinRim = Color(0x24FFFFFF)
    val glassThinHighlight = Color(0x38FFFFFF)

    val glassRegularFill = Color(0x9E10141F)
    val glassRegularRim = Color(0x1FFFFFFF)

    val glassThickFillBlur = Color(0xB80E121C)
    val glassThickFillFallback = Color(0xF00E121C)
    val glassThickRim = Color(0x29FFFFFF)
    val glassThickHighlight = Color(0x3DFFFFFF)

    val glassPressedOverlay = Color(0x0FFFFFFF)
    val glassLaunchFill = Color(0xEB6E9BFF)
    val glassViewport = Color(0xCC0A0B0E)

    private val accentCobalt = AccentColors(
        primary = accent,
        border = accentBorder,
        onAccent = onAccent,
        softFill = Color(0x266E9BFF),
        launchFill = glassLaunchFill
    )
    private val accentEmerald = AccentColors(
        primary = Color(0xFF3DD68C),
        border = Color(0x993DD68C),
        onAccent = Color(0xFF06160E),
        softFill = Color(0x263DD68C),
        launchFill = Color(0xEB3DD68C)
    )
    private val accentAmber = AccentColors(
        primary = Color(0xFFFFB454),
        border = Color(0x99FFB454),
        onAccent = Color(0xFF1A1003),
        softFill = Color(0x26FFB454),
        launchFill = Color(0xEBFFB454)
    )
    private val accentRose = AccentColors(
        primary = Color(0xFFFF758F),
        border = Color(0x99FF758F),
        onAccent = Color(0xFF1C060B),
        softFill = Color(0x26FF758F),
        launchFill = Color(0xEBFF758F)
    )

    private val agentOpenCodeColor = Color(0xFF6E9BFF)
    private val agentClaudeColor = Color(0xFFFF9F68)
    private val agentAgyColor = Color(0xFF56D4DD)
    private val agentCodexColor = Color(0xFF3DD68C)
    private val agentShellColor = Color(0xFFB3BACB)

    private val obsidianPalette = TerminalPaletteColors(
        background = Color(0xFF0A0B0E),
        foreground = Color(0xFFECEEF2),
        ansi = listOf(
            Color(0xFF1B1E26), Color(0xFFFF6B6B), Color(0xFF3DD68C), Color(0xFFFFB454),
            Color(0xFF6E9BFF), Color(0xFFC792EA), Color(0xFF56D4DD), Color(0xFFD5DAE5),
            Color(0xFF4F5666), Color(0xFFFF8787), Color(0xFF5EE8A5), Color(0xFFFFCB7C),
            Color(0xFF8FB2FF), Color(0xFFD9AEF5), Color(0xFF7BE3EA), Color(0xFFF7F9FC)
        )
    )

    private val tokyoNightPalette = TerminalPaletteColors(
        background = Color(0xFF1A1B26),
        foreground = Color(0xFFC0CAF5),
        ansi = listOf(
            Color(0xFF15161E), Color(0xFFF7768E), Color(0xFF9ECE6A), Color(0xFFE0AF68),
            Color(0xFF7AA2F7), Color(0xFFBB9AF7), Color(0xFF7DCFFF), Color(0xFFA9B1D6),
            Color(0xFF414868), Color(0xFFF7768E), Color(0xFF9ECE6A), Color(0xFFE0AF68),
            Color(0xFF7AA2F7), Color(0xFFBB9AF7), Color(0xFF7DCFFF), Color(0xFFC0CAF5)
        )
    )

    private val catppuccinPalette = TerminalPaletteColors(
        background = Color(0xFF1E1E2E),
        foreground = Color(0xFFCDD6F4),
        ansi = listOf(
            Color(0xFF45475A), Color(0xFFF38BA8), Color(0xFFA6E3A1), Color(0xFFF9E2AF),
            Color(0xFF89B4FA), Color(0xFFF5C2E7), Color(0xFF94E2D5), Color(0xFFBAC2DE),
            Color(0xFF585B70), Color(0xFFF38BA8), Color(0xFFA6E3A1), Color(0xFFF9E2AF),
            Color(0xFF89B4FA), Color(0xFFF5C2E7), Color(0xFF94E2D5), Color(0xFFA6ADC8)
        )
    )

    private val gruvboxPalette = TerminalPaletteColors(
        background = Color(0xFF1D2021),
        foreground = Color(0xFFEBDBB2),
        ansi = listOf(
            Color(0xFF282828), Color(0xFFCC241D), Color(0xFF98971A), Color(0xFFD79921),
            Color(0xFF458588), Color(0xFFB16286), Color(0xFF689D6A), Color(0xFFA89984),
            Color(0xFF928374), Color(0xFFFB4934), Color(0xFFB8BB26), Color(0xFFFABD2F),
            Color(0xFF83A598), Color(0xFFD3869B), Color(0xFF8EC07C), Color(0xFFEBDBB2)
        )
    )

    fun accentColors(preset: AccentPreset): AccentColors = when (preset) {
        AccentPreset.Cobalt -> accentCobalt
        AccentPreset.Emerald -> accentEmerald
        AccentPreset.Amber -> accentAmber
        AccentPreset.Rose -> accentRose
    }

    fun backdropPrimaryBlob(preset: AccentPreset): Color = when (preset) {
        AccentPreset.Cobalt -> backdropBlobBlue
        AccentPreset.Emerald -> backdropBlobEmerald
        AccentPreset.Amber -> backdropBlobAmber
        AccentPreset.Rose -> backdropBlobRose
    }

    fun agentColor(agent: Agent): Color = when (agent) {
        Agent.OpenCode -> agentOpenCodeColor
        Agent.ClaudeCode -> agentClaudeColor
        Agent.Agy -> agentAgyColor
        Agent.Codex -> agentCodexColor
        Agent.Shell -> agentShellColor
    }

    fun terminalPalette(scheme: TerminalScheme): TerminalPaletteColors = when (scheme) {
        TerminalScheme.Obsidian -> obsidianPalette
        TerminalScheme.TokyoNight -> tokyoNightPalette
        TerminalScheme.CatppuccinMocha -> catppuccinPalette
        TerminalScheme.GruvboxDark -> gruvboxPalette
    }

    const val DISABLED_ALPHA = 0.40f
    const val PRESS_SCALE = 0.97f

    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val space20 = 20.dp
    val space24 = 24.dp

    val screenHorizontal = 12.dp
    val topBarHeight = 48.dp
    val actionBarHeight = 48.dp
    val attachmentRowHeight = 40.dp
    val bannerHeight = 44.dp
    val pillHeight = 32.dp
    val actionKeyHeight = 40.dp
    val chipHeight = 32.dp
    val touchTargetMin = 48.dp
    val actionKeyMin = 44.dp
    val ptyDotSize = 6.dp

    val radiusChip = 10.dp
    val radiusButton = 12.dp
    val radiusPill = 16.dp
    val radiusSheetTop = 20.dp

    val radiusGlassChip = 12.dp
    val radiusGlassCard = 18.dp
    val radiusGlassPill = 999.dp
    val radiusGlassSheetTop = 28.dp

    val iconSize = 20.dp
    val sheetHandleWidth = 36.dp
    val sheetHandleHeight = 4.dp

    fun hairlineWidth(density: Density): Dp = if (density.density < 2.0f) 1.dp else 0.5.dp
}
