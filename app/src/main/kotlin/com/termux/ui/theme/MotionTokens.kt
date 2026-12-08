package com.termux.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.termux.ui.sheets.isAnimatorEnabled
import kotlinx.coroutines.delay

object MotionTokens {
    val easeOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    fun <T> snappySpring() = spring<T>(dampingRatio = 0.82f, stiffness = 520f)
    fun <T> softSpring() = spring<T>(dampingRatio = 0.86f, stiffness = 420f)
    fun <T> pressSpring() = spring<T>(dampingRatio = 0.78f, stiffness = 560f)
}

fun Modifier.pressSpringScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = Tokens.PRESS_SCALE
): Modifier = composed {
    val context = LocalContext.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = if (animate) MotionTokens.pressSpring() else snap(),
        label = "pressSpringScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.staggeredEntrance(
    index: Int,
    key: Any? = Unit,
    offsetY: Dp = 10.dp
): Modifier = composed {
    val context = LocalContext.current
    val density = LocalDensity.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    val progress = remember(key) { Animatable(if (animate) 0f else 1f) }
    val travelPx = with(density) { offsetY.toPx() }

    LaunchedEffect(key, animate) {
        if (!animate) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val delayMs = (index.coerceIn(0, 5) * 28L)
        if (delayMs > 0L) delay(delayMs)
        progress.animateTo(1f, MotionTokens.softSpring())
    }

    this.graphicsLayer {
        val v = progress.value.coerceIn(0f, 1.05f)
        alpha = v.coerceIn(0f, 1f)
        translationY = (1f - v) * travelPx
        val scale = 0.96f + 0.04f * v.coerceIn(0f, 1f)
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.breathingPulse(
    active: Boolean,
    minAlpha: Float = 0.55f,
    maxScale: Float = 1.16f
): Modifier = composed {
    val context = LocalContext.current
    val animate = remember(context) { isAnimatorEnabled(context) }
    if (!active || !animate) return@composed this

    val transition = rememberInfiniteTransition(label = "breathingPulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathingPhase"
    )
    this.graphicsLayer {
        alpha = minAlpha + (1f - minAlpha) * phase
        val scale = 1f + (maxScale - 1f) * phase
        scaleX = scale
        scaleY = scale
    }
}
