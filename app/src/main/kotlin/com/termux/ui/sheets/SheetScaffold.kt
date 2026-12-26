package com.termux.ui.sheets

import android.content.Context
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.termux.state.GlassMode
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.GlassWindowBlur
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThickSurface
import com.termux.ui.theme.launchFill
import com.termux.ui.theme.onAccentColor
import com.termux.ui.theme.sheetTopRadius
import com.termux.ui.theme.topHighlight
import kotlinx.coroutines.launch

val AppleEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

fun isAnimatorEnabled(context: Context): Boolean = try {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
} catch (_: Throwable) {
    true
}

@Composable
fun SheetScaffold(
    secureWindow: Boolean = false,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(requestDismiss: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val glass = LocalGlassTheme.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val animate = remember(context) { isAnimatorEnabled(context) }

    val progress = remember { Animatable(if (animate) 0f else 1f) }
    val dragOffsetPx = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(animate) {
        if (animate) {
            progress.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 460f))
        } else {
            progress.snapTo(1f)
        }
    }

    val dismissAnimated: () -> Unit = {
        scope.launch {
            if (animate) {
                progress.animateTo(0f, tween(durationMillis = 160, easing = CubicBezierEasing(0f, 0f, 0.2f, 1f)))
            }
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = dismissAnimated,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            GlassWindowBlur.applyDialogBlur(
                window = dialogWindow,
                context = context,
                enabled = glass.effectiveMode == GlassMode.On,
                secureWindow = secureWindow
            )
        }

        CompositionLocalProvider(LocalGlassTheme provides glass) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxSheetHeight = maxHeight * 0.85f
                val fallbackOffsetPx = with(density) { 420.dp.toPx() }
                val stroke = Tokens.hairlineWidth(density)
                val topRadius = glass.sheetTopRadius()
                val sheetShape = RoundedCornerShape(topStart = topRadius, topEnd = topRadius)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val hiddenRatio = if (sheetHeightPx > 0) {
                                (dragOffsetPx.value / sheetHeightPx.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val scrimAlpha = (progress.value * (1f - hiddenRatio * 0.6f)).coerceIn(0f, 1f)
                            val topAreaHeight = if (glass.windowBlurActive && sheetHeightPx > 0) {
                                (size.height - sheetHeightPx.toFloat() + topRadius.toPx()).coerceAtLeast(0f)
                            } else {
                                size.height
                            }
                            drawRect(
                                color = Tokens.scrim.copy(alpha = Tokens.scrim.alpha * scrimAlpha),
                                topLeft = Offset.Zero,
                                size = Size(size.width, topAreaHeight)
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = dismissAnimated
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .onSizeChanged { sheetHeightPx = it.height }
                        .graphicsLayer {
                            val travelPx = if (sheetHeightPx > 0) sheetHeightPx.toFloat() else fallbackOffsetPx
                            translationY = (1f - progress.value) * travelPx + dragOffsetPx.value
                            alpha = (0.92f + 0.08f * progress.value).coerceIn(0f, 1f)
                        }
                        .glassThickSurface(glass = glass, shape = sheetShape, solidStroke = stroke)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                        .pointerInput(animate) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, dragAmount ->
                                    scope.launch {
                                        dragOffsetPx.snapTo((dragOffsetPx.value + dragAmount).coerceAtLeast(0f))
                                    }
                                },
                                onDragEnd = {
                                    if (dragOffsetPx.value > 140f) {
                                        dismissAnimated()
                                    } else {
                                        scope.launch {
                                            if (animate) {
                                                dragOffsetPx.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 520f))
                                            } else {
                                                dragOffsetPx.snapTo(0f)
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        if (animate) {
                                            dragOffsetPx.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 520f))
                                        } else {
                                            dragOffsetPx.snapTo(0f)
                                        }
                                    }
                                }
                            )
                        }
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = Tokens.space16, vertical = Tokens.space8)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = Tokens.space12)
                            .width(Tokens.sheetHandleWidth)
                            .height(Tokens.sheetHandleHeight)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Tokens.handle)
                    )
                    content(dismissAnimated)
                    Spacer(modifier = Modifier.height(Tokens.space8))
                }
            }
        }
    }
}

@Composable
fun SheetPrimaryButton(
    text: String,
    enabled: Boolean = true,
    loadingText: String? = null,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalGlassTheme.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) Tokens.PRESS_SCALE else 1f,
        animationSpec = if (animate) tween(90, easing = AppleEaseOut) else snap(),
        label = "sheetButtonScale"
    )
    val labelSpec = if (animate) tween<Float>(120, easing = AppleEaseOut) else snap()
    val btnShape = RoundedCornerShape(glass.chipRadius())
    val btnBg = when {
        enabled -> glass.launchFill()
        glass.isGlass -> Tokens.glassThinFill
        else -> Tokens.elevated
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Tokens.touchTargetMin)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(btnShape)
            .background(btnBg)
            .let { if (enabled && glass.isGlass) it.topHighlight(Tokens.glassThinHighlight) else it }
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = if (isLoading && loadingText != null) loadingText else text,
            animationSpec = labelSpec,
            label = "sheetButtonLabel"
        ) { currentLabel ->
            Text(
                text = currentLabel,
                style = AgentTypography.label,
                color = if (enabled) glass.onAccentColor() else Tokens.textTertiary
            )
        }
    }
}
