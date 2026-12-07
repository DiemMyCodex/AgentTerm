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
    val textSecondary = Color(0xFFA3A9B8)
    val textTertiary = Color(0xFF868CA0)

    val accent = Color(0xFF6E9BFF)
    val accentBorder = Color(0x996E9BFF)
    val onAccent = Color(0xFF0A0B0E)

    val statusAlive = Color(0xFF3DD68C)
    val statusDead = Color(0xFFFF6B6B)
    val statusDeadBorder = Color(0x80FF6B6B)

    val scrim = Color(0x7A000000)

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

    val iconSize = 20.dp
    val sheetHandleWidth = 36.dp
    val sheetHandleHeight = 4.dp

    fun hairlineWidth(density: Density): Dp = if (density.density < 2.0f) 1.dp else 0.5.dp
}
