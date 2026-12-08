package com.termux.ui.actionbar

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.termux.shared.termux.extrakeys.ExtraKeysConstants
import com.termux.shared.termux.extrakeys.ExtraKeysInfo
import com.termux.shared.termux.extrakeys.ExtraKeysView
import com.termux.shared.termux.settings.properties.TermuxAppSharedProperties
import com.termux.shared.termux.settings.properties.TermuxPropertyConstants
import com.termux.shared.termux.terminal.io.TerminalExtraKeys
import com.termux.state.AttachKind
import com.termux.ui.attach.AttachButton
import com.termux.ui.terminal.TerminalViewportHolder
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chromeBorder
import com.termux.ui.theme.glassChromeBar

private fun buildKeyBackground(
    fillArgb: Int,
    pressedArgb: Int,
    rimArgb: Int,
    radiusPx: Float,
    strokePx: Int,
    insetPx: Int
): InsetDrawable {
    fun pill(bg: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusPx
        setColor(bg)
        setStroke(strokePx, rimArgb)
    }
    val states = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), pill(pressedArgb))
        addState(intArrayOf(android.R.attr.state_selected), pill(pressedArgb))
        addState(intArrayOf(), pill(fillArgb))
    }
    return InsetDrawable(states, insetPx)
}

private fun loadExtraKeysInfo(context: Context): ExtraKeysInfo {
    val props = TermuxAppSharedProperties.init(context)
    props.loadTermuxPropertiesFromDisk()
    val rawKeys = (props.getInternalPropertyValue(TermuxPropertyConstants.KEY_EXTRA_KEYS, true) as? String)
        ?.takeIf { it.isNotBlank() } ?: TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS
    val style = (props.getInternalPropertyValue(TermuxPropertyConstants.KEY_EXTRA_KEYS_STYLE, true) as? String)
        ?.takeIf { it.isNotBlank() } ?: TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE
    return try {
        ExtraKeysInfo(rawKeys, style, ExtraKeysConstants.CONTROL_CHARS_ALIASES)
    } catch (_: Throwable) {
        ExtraKeysInfo(
            TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS,
            TermuxPropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE,
            ExtraKeysConstants.CONTROL_CHARS_ALIASES
        )
    }
}

@Composable
fun ShellExtraKeysBar(
    hasActiveSession: Boolean,
    attachMode: AttachKind,
    reloadTick: Int,
    viewportHolder: TerminalViewportHolder,
    onAttachClick: () -> Unit,
    onAttachToggleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(density)

    val info = remember(context, reloadTick) { loadExtraKeysInfo(context) }
    val rowCount = info.matrix.size.coerceIn(1, 3)
    val rowHeight = if (rowCount >= 2) (rowCount * 38).dp else Tokens.actionBarHeight
    val heightPx = with(density) { rowHeight.toPx() }

    val textColor = Tokens.textSecondary.toArgb()
    val activeTextColor = Tokens.accent.toArgb()
    val buttonBg = (if (glass.isGlass) Tokens.glassThinFill else Tokens.elevated).toArgb()
    val activeBg = (
        if (glass.isGlass) Tokens.glassPressedOverlay.compositeOver(Tokens.glassThinFill) else Tokens.pressed
        ).toArgb()
    val allCaps = remember(context, reloadTick) {
        TermuxAppSharedProperties.init(context).shouldExtraKeysTextBeAllCaps()
    }

    val radiusPx = with(density) { (if (glass.isGlass) 10.dp else 6.dp).toPx() }
    val rimArgb = (if (glass.isGlass) Tokens.glassThinRim else Tokens.hairline).toArgb()
    val strokePx = with(density) { (if (glass.isGlass) 1.dp else stroke).roundToPx().coerceAtLeast(1) }
    val insetPx = with(density) { 2.dp.roundToPx() }

    DisposableEffect(Unit) {
        onDispose { viewportHolder.extraKeysView = null }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassChromeBar(glass)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (glass.isGlass) 1.dp else stroke)
                .background(glass.chromeBorder())
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Tokens.space8, end = Tokens.space4),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AttachButton(
                mode = attachMode,
                enabled = hasActiveSession,
                onClick = onAttachClick,
                onLongPress = onAttachToggleMode,
                modifier = Modifier.width(Tokens.actionKeyMin)
            )
            AndroidView(
                modifier = Modifier
                    .weight(1f)
                    .height(rowHeight),
                factory = { ctx ->
                    ExtraKeysView(ctx, null).apply {
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        viewportHolder.extraKeysView = this
                    }
                },
                update = { view ->
                    viewportHolder.extraKeysView = view
                    view.setButtonTextAllCaps(allCaps)
                    view.setButtonColors(textColor, activeTextColor, buttonBg, activeBg)
                    view.extraKeysViewClient = viewportHolder.view?.let { TerminalExtraKeys(it) }
                    val cacheKey = "$reloadTick:${glass.isGlass}:$rowCount"
                    if (view.tag != cacheKey) {
                        view.tag = cacheKey
                        view.reload(info, heightPx)
                        for (i in 0 until view.childCount) {
                            view.getChildAt(i)?.let { child ->
                                child.background = buildKeyBackground(
                                    fillArgb = buttonBg,
                                    pressedArgb = activeBg,
                                    rimArgb = rimArgb,
                                    radiusPx = radiusPx,
                                    strokePx = strokePx,
                                    insetPx = insetPx
                                )
                                if (child is android.widget.TextView) {
                                    child.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}
