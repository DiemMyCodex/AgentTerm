package com.termux.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.termux.state.AccentPreset
import com.termux.state.GlassMode
import com.termux.state.TerminalScheme

@Immutable
data class GlassThemeState(
    val requestedMode: GlassMode = GlassMode.On,
    val effectiveMode: GlassMode = GlassMode.On,
    val windowBlurActive: Boolean = false,
    val accentPreset: AccentPreset = AccentPreset.Cobalt,
    val terminalScheme: TerminalScheme = TerminalScheme.Obsidian
) {
    val isGlass: Boolean get() = effectiveMode != GlassMode.Off
    val accent: AccentColors get() = Tokens.accentColors(accentPreset)
}

val LocalGlassTheme = staticCompositionLocalOf { GlassThemeState() }

fun GlassThemeState.chipRadius(): Dp = if (isGlass) Tokens.radiusGlassChip else Tokens.radiusChip
fun GlassThemeState.cardRadius(): Dp = if (isGlass) Tokens.radiusGlassCard else Tokens.radiusChip
fun GlassThemeState.pillRadius(): Dp = if (isGlass) Tokens.radiusGlassPill else Tokens.radiusPill
fun GlassThemeState.sheetTopRadius(): Dp = if (isGlass) Tokens.radiusGlassSheetTop else Tokens.radiusSheetTop
fun GlassThemeState.chromeFill(): Color = if (isGlass) Tokens.glassRegularFill else Tokens.surface
fun GlassThemeState.chromeBorder(): Color = if (isGlass) Tokens.glassRegularRim else Tokens.hairline
fun GlassThemeState.accentColor(): Color = accent.primary
fun GlassThemeState.accentBorderColor(): Color = accent.border
fun GlassThemeState.onAccentColor(): Color = accent.onAccent

fun GlassThemeState.viewportFill(): Color {
    val schemeBg = Tokens.terminalPalette(terminalScheme).background
    return if (isGlass) schemeBg.copy(alpha = Tokens.glassViewport.alpha) else schemeBg
}

fun GlassThemeState.launchFill(): Color = if (isGlass) accent.launchFill else accent.primary

fun GlassThemeState.sheetFill(): Color = when {
    !isGlass -> Tokens.surface
    windowBlurActive -> Tokens.glassThickFillBlur
    else -> Tokens.glassThickFillFallback
}

fun GlassThemeState.sheetBorder(): Color = if (isGlass) Tokens.glassThickRim else Tokens.hairlineSheet

fun GlassThemeState.thinFill(pressed: Boolean = false, fallbackSolid: Color = Tokens.elevated): Color {
    if (!isGlass) return if (pressed) Tokens.pressed else fallbackSolid
    return if (pressed) Tokens.glassPressedOverlay.compositeOver(Tokens.glassThinFill) else Tokens.glassThinFill
}

private val thinSheenBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.08f),
    0.45f to Color.White.copy(alpha = 0.015f),
    1f to Color.Black.copy(alpha = 0.06f)
)

private val regularSheenBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.055f),
    0.5f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.08f)
)

private val thickSheenBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.09f),
    0.22f to Color.White.copy(alpha = 0.025f),
    1f to Color.Black.copy(alpha = 0.05f)
)

private val thinSpecularRim = Brush.verticalGradient(
    0f to Tokens.glassThinHighlight,
    0.45f to Tokens.glassThinRim,
    1f to Color.White.copy(alpha = 0.07f)
)

private val thickSpecularRim = Brush.verticalGradient(
    0f to Tokens.glassThickHighlight,
    0.35f to Tokens.glassThickRim,
    1f to Color.White.copy(alpha = 0.08f)
)

fun Modifier.topHighlight(color: Color, strokeWidth: Dp = 1.dp): Modifier = this.drawWithContent {
    drawContent()
    val strokePx = strokeWidth.toPx()
    drawLine(
        color = color,
        start = Offset(0f, strokePx * 0.5f),
        end = Offset(size.width, strokePx * 0.5f),
        strokeWidth = strokePx
    )
}

fun Modifier.glassChromeBar(glass: GlassThemeState): Modifier {
    val base = this.background(glass.chromeFill())
    return if (glass.isGlass) base.background(regularSheenBrush) else base
}

fun Modifier.glassThinSurface(
    glass: GlassThemeState,
    shape: Shape,
    solidStroke: Dp,
    pressed: Boolean = false,
    selected: Boolean = false,
    solidFill: Color = Tokens.elevated
): Modifier {
    val fill = glass.thinFill(pressed = pressed, fallbackSolid = solidFill)
    val clipped = this
        .clip(shape)
        .background(fill)
        .let { if (glass.isGlass) it.background(thinSheenBrush) else it }
    return when {
        selected -> clipped.border(width = 1.dp, color = glass.accentBorderColor(), shape = shape)
        glass.isGlass -> clipped.border(width = 1.dp, brush = thinSpecularRim, shape = shape)
        else -> clipped.border(width = solidStroke, color = Tokens.hairline, shape = shape)
    }
}

fun Modifier.glassRegularSurface(
    glass: GlassThemeState,
    shape: Shape,
    solidStroke: Dp
): Modifier {
    val clipped = this
        .clip(shape)
        .background(glass.chromeFill())
        .let { if (glass.isGlass) it.background(regularSheenBrush) else it }
    return if (glass.isGlass) {
        clipped.border(width = 1.dp, brush = thinSpecularRim, shape = shape)
    } else {
        clipped.border(width = solidStroke, color = glass.chromeBorder(), shape = shape)
    }
}

fun Modifier.glassThickSurface(
    glass: GlassThemeState,
    shape: Shape,
    solidStroke: Dp
): Modifier {
    val clipped = this
        .clip(shape)
        .background(glass.sheetFill())
        .let { if (glass.isGlass) it.background(thickSheenBrush) else it }
    return if (glass.isGlass) {
        clipped.border(width = 1.dp, brush = thickSpecularRim, shape = shape)
    } else {
        clipped.border(width = solidStroke, color = glass.sheetBorder(), shape = shape)
    }
}
