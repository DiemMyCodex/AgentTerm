package com.termux.ui.sheets

import android.app.Activity
import android.content.Context
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.Tokens
import kotlinx.coroutines.launch

fun isAnimatorEnabled(context: Context): Boolean {
    return try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    } catch (_: Throwable) {
        true
    }
}

@Composable
fun SheetScaffold(
    secureWindow: Boolean = false,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(requestDismiss: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val animate = remember(context) { isAnimatorEnabled(context) }

    if (secureWindow) {
        DisposableEffect(context) {
            val activity = context as? Activity
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            onDispose {
                activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    val progress = remember { Animatable(if (animate) 0f else 1f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animate) {
        if (animate) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 520f)
            )
        } else {
            progress.snapTo(1f)
        }
    }

    val dismissAnimated: () -> Unit = {
        scope.launch {
            if (animate) {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 160, easing = CubicBezierEasing(0f, 0f, 0.2f, 1f))
                )
            }
            onDismiss()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val maxSheetHeight = maxHeight * 0.85f
        val hiddenOffsetPx = with(density) { 420.dp.toPx() }
        val stroke = Tokens.hairlineWidth(density)
        val sheetShape = RoundedCornerShape(
            topStart = Tokens.radiusSheetTop,
            topEnd = Tokens.radiusSheetTop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Tokens.scrim.copy(alpha = Tokens.scrim.alpha * progress.value))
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
                .graphicsLayer {
                    val animOffset = (1f - progress.value) * hiddenOffsetPx
                    translationY = animOffset + dragOffsetPx
                }
                .clip(sheetShape)
                .background(Tokens.surface)
                .border(width = stroke, color = Tokens.hairlineSheet, shape = sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                        },
                        onDragEnd = {
                            if (dragOffsetPx > 140f) {
                                dismissAnimated()
                            } else {
                                dragOffsetPx = 0f
                            }
                        },
                        onDragCancel = { dragOffsetPx = 0f }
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
    val animate = remember(context) { isAnimatorEnabled(context) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) Tokens.PRESS_SCALE else 1f,
        animationSpec = if (animate) tween(90, easing = FastOutSlowInEasing) else snap(),
        label = "sheetButtonScale"
    )
    val labelSpec = if (animate) tween<Float>(120, easing = FastOutSlowInEasing) else snap()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(Tokens.touchTargetMin)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(Tokens.radiusButton))
            .background(if (enabled) Tokens.accent else Tokens.elevated)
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
                color = if (enabled) Tokens.onAccent else Tokens.textTertiary
            )
        }
    }
}
