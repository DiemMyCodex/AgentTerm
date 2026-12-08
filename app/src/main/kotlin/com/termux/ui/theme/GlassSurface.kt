package com.termux.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.termux.state.GlassMode

@Immutable
data class GlassThemeState(
    val requestedMode: GlassMode = GlassMode.On,
    val effectiveMode: GlassMode = GlassMode.On,
    val windowBlurActive: Boolean = false
) {
    val isGlass: Boolean get() = effectiveMode != GlassMode.Off
}

val LocalGlassTheme = staticCompositionLocalOf { GlassThemeState() }

fun GlassThemeState.chipRadius(): Dp = if (isGlass) Tokens.radiusGlassChip else Tokens.radiusChip
fun GlassThemeState.cardRadius(): Dp = if (isGlass) Tokens.radiusGlassCard else Tokens.radiusChip
fun GlassThemeState.pillRadius(): Dp = if (isGlass) Tokens.radiusGlassPill else Tokens.radiusPill
fun GlassThemeState.sheetTopRadius(): Dp = if (isGlass) Tokens.radiusGlassSheetTop else Tokens.radiusSheetTop
fun GlassThemeState.chromeFill(): Color = if (isGlass) Tokens.glassRegularFill else Tokens.surface
fun GlassThemeState.chromeBorder(): Color = if (isGlass) Tokens.glassRegularRim else Tokens.hairline
fun GlassThemeState.viewportFill(): Color = if (isGlass) Tokens.glassViewport else Tokens.canvas
fun GlassThemeState.launchFill(): Color = if (isGlass) Tokens.glassLaunchFill else Tokens.accent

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

fun Modifier.glassThinSurface(
    glass: GlassThemeState,
    shape: Shape,
    solidStroke: Dp,
    pressed: Boolean = false,
    selected: Boolean = false,
    solidFill: Color = Tokens.elevated
): Modifier {
    val fill = glass.thinFill(pressed = pressed, fallbackSolid = solidFill)
    val rimWidth = when {
        selected -> 1.dp
        glass.isGlass -> 1.dp
        else -> solidStroke
    }
    val rimColor = when {
        selected -> Tokens.accentBorder
        glass.isGlass -> Tokens.glassThinRim
        else -> Tokens.hairline
    }
    val base = this
        .clip(shape)
        .background(fill)
        .border(width = rimWidth, color = rimColor, shape = shape)
    return if (glass.isGlass) base.topHighlight(Tokens.glassThinHighlight) else base
}

fun Modifier.glassRegularSurface(
    glass: GlassThemeState,
    shape: Shape,
    solidStroke: Dp
): Modifier {
    val rimWidth = if (glass.isGlass) 1.dp else solidStroke
    return this
        .clip(shape)
        .background(glass.chromeFill())
        .border(width = rimWidth, color = glass.chromeBorder(), shape = shape)
}

fun Modifier.glassThickSurface(
    glass: GlassThemeState,
    shape: Shape,
    solidStroke: Dp
): Modifier {
    val rimWidth = if (glass.isGlass) 1.dp else solidStroke
    val base = this
        .clip(shape)
        .background(glass.sheetFill())
        .border(width = rimWidth, color = glass.sheetBorder(), shape = shape)
    return if (glass.isGlass) base.topHighlight(Tokens.glassThickHighlight) else base
}
