package com.termux.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
