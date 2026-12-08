package com.termux.ui.terminal

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.graphics.toArgb
import com.termux.shared.termux.extrakeys.ExtraKeysView
import com.termux.shared.termux.extrakeys.SpecialButton
import com.termux.shared.termux.settings.properties.TermuxAppSharedProperties
import com.termux.state.GlassSettingsStore
import com.termux.terminal.TerminalColors
import com.termux.terminal.TerminalSession
import com.termux.terminal.TextStyle
import com.termux.ui.theme.Tokens
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient

fun applySessionPalette(colors: TerminalColors?) {
    colors ?: return
    colors.mCurrentColors[TextStyle.COLOR_INDEX_BACKGROUND] = Tokens.canvas.toArgb()
    colors.mCurrentColors[TextStyle.COLOR_INDEX_FOREGROUND] = Tokens.textPrimary.toArgb()
    colors.mCurrentColors[TextStyle.COLOR_INDEX_CURSOR] = Tokens.accent.toArgb()
}

fun applyDefaultTerminalPalette() {
    TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_BACKGROUND] = Tokens.canvas.toArgb()
    TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND] = Tokens.textPrimary.toArgb()
    TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR] = Tokens.accent.toArgb()
}

class AgentTerminalViewClient(
    private val context: Context,
    private val terminalViewProvider: () -> TerminalView,
    private val extraKeysProvider: () -> ExtraKeysView?,
    private val fontSizeSpProvider: () -> Int,
    private val onFontSizeChange: (Int) -> Unit,
    private val isSelectedProvider: () -> Boolean,
    private val imeComposingProvider: () -> Boolean = { true },
    private val onTap: () -> Unit
) : TerminalViewClient {

    private var virtualCtrlDown = false
    private var virtualFnDown = false

    override fun onScale(scale: Float): Float {
        if (scale < 0.9f || scale > 1.1f) {
            val delta = if (scale > 1.1f) 1 else -1
            val current = fontSizeSpProvider()
            val next = (current + delta).coerceIn(GlassSettingsStore.MIN_FONT_SP, GlassSettingsStore.MAX_FONT_SP)
            if (next != current) onFontSizeChange(next)
            return 1f
        }
        return scale
    }

    override fun onSingleTapUp(e: MotionEvent) {
        val view = terminalViewProvider()
        view.requestFocus()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
        onTap()
    }

    override fun shouldBackButtonBeMappedToEscape(): Boolean =
        TermuxAppSharedProperties.init(context).isBackKeyTheEscapeKey

    override fun shouldEnforceCharBasedInput(): Boolean =
        TermuxAppSharedProperties.init(context).shouldEnforceCharBasedInput()

    override fun shouldUseImeComposing(): Boolean = imeComposingProvider()
    override fun shouldUseCtrlSpaceWorkaround(): Boolean = false
    override fun isTerminalViewSelected(): Boolean = isSelectedProvider()
    override fun copyModeChanged(copyMode: Boolean) = Unit

    override fun onKeyDown(keyCode: Int, e: KeyEvent, session: TerminalSession): Boolean {
        val volumeDisabled = TermuxAppSharedProperties.init(context).areVirtualVolumeKeysDisabled()
        if (!volumeDisabled) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                virtualCtrlDown = true
                return true
            }
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                virtualFnDown = true
                return true
            }
        }
        return false
    }

    override fun onKeyUp(keyCode: Int, e: KeyEvent): Boolean {
        val volumeDisabled = TermuxAppSharedProperties.init(context).areVirtualVolumeKeysDisabled()
        if (!volumeDisabled) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                virtualCtrlDown = false
                return true
            }
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                virtualFnDown = false
                return true
            }
        }
        return false
    }

    override fun onLongPress(event: MotionEvent): Boolean = false
    override fun readControlKey(): Boolean =
        virtualCtrlDown || extraKeysProvider()?.readSpecialButton(SpecialButton.CTRL, true) == true
    override fun readAltKey(): Boolean =
        extraKeysProvider()?.readSpecialButton(SpecialButton.ALT, true) == true
    override fun readShiftKey(): Boolean =
        extraKeysProvider()?.readSpecialButton(SpecialButton.SHIFT, true) == true
    override fun readFnKey(): Boolean =
        virtualFnDown || extraKeysProvider()?.readSpecialButton(SpecialButton.FN, true) == true
    override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession): Boolean = false

    override fun onEmulatorSet() {
        applySessionPalette(terminalViewProvider().mEmulator?.mColors)
    }

    override fun logError(tag: String?, message: String?) = Unit
    override fun logWarn(tag: String?, message: String?) = Unit
    override fun logInfo(tag: String?, message: String?) = Unit
    override fun logDebug(tag: String?, message: String?) = Unit
    override fun logVerbose(tag: String?, message: String?) = Unit
    override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) = Unit
    override fun logStackTrace(tag: String?, e: Exception?) = Unit
}
