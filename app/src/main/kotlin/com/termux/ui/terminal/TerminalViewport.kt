package com.termux.ui.terminal

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import com.termux.R
import com.termux.state.Agent
import com.termux.state.BannerState
import com.termux.state.PtyState
import com.termux.state.SessionUi
import com.termux.terminal.TerminalColors
import com.termux.terminal.TerminalSession
import com.termux.terminal.TextStyle
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.Tokens
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient

class TerminalViewportHolder {
    var view: TerminalView? = null
    var attachedSessionId: String? = null
    var appliedFontPx: Int = -1
}

@Composable
fun TerminalViewport(
    activeSession: SessionUi?,
    terminalSession: TerminalSession?,
    fontSizeSp: Int,
    isSheetOpen: Boolean,
    banner: BannerState?,
    holder: TerminalViewportHolder,
    onBindView: (TerminalView) -> Unit,
    onUnbindView: (TerminalView) -> Unit,
    onLaunchAgent: () -> Unit,
    onRestartSession: () -> Unit,
    onGrantStorage: () -> Unit,
    onCopyInstallCommand: (String) -> Unit,
    onDismissBanner: () -> Unit,
    onTerminalTapped: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sheetOpenState by rememberUpdatedState(isSheetOpen)
    val fontSizePx = remember(fontSizeSp, density) {
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            fontSizeSp.coerceIn(11, 18).toFloat(),
            context.resources.displayMetrics
        ).toInt().coerceAtLeast(12)
    }

    val monoTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono_regular) ?: Typeface.MONOSPACE
    }

    DisposableEffect(Unit) {
        onDispose {
            holder.view?.let(onUnbindView)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Tokens.canvas)
    ) {
        if (activeSession == null || terminalSession == null) {
            EmptyState(onLaunchAgent = onLaunchAgent)
        } else {
            val activeId = activeSession.id
            val showStartingOverlay = activeSession.pty is PtyState.Starting

            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Tokens.space8),
                factory = { ctx ->
                    applyDefaultTerminalPalette()
                    TerminalView(ctx, null).apply {
                        setBackgroundColor(Tokens.canvas.toArgb())
                        setTerminalViewClient(
                            AgentTerminalViewClient(
                                context = ctx,
                                terminalViewProvider = { this },
                                isSelectedProvider = { !sheetOpenState },
                                onTap = onTerminalTapped
                            )
                        )
                        setTextSize(fontSizePx)
                        setTypeface(monoTypeface)
                        isFocusable = true
                        isFocusableInTouchMode = true
                        isVerticalScrollBarEnabled = true
                        scrollBarSize = with(density) { 2.dp.roundToPx() }.coerceAtLeast(2)
                        addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                            if ((right - left) != (oldRight - oldLeft) || (bottom - top) != (oldBottom - oldTop)) {
                                post {
                                    updateSize()
                                    setTopRow(0)
                                    invalidate()
                                }
                            }
                        }
                        holder.view = this
                        holder.appliedFontPx = fontSizePx
                        onBindView(this)
                    }
                },
                update = { view ->
                    holder.view = view
                    onBindView(view)
                    if (holder.appliedFontPx != fontSizePx) {
                        view.setTextSize(fontSizePx)
                        holder.appliedFontPx = fontSizePx
                    }
                    if (holder.attachedSessionId != activeId || view.currentSession !== terminalSession) {
                        holder.attachedSessionId = activeId
                        view.attachSession(terminalSession)
                        terminalSession.emulator?.mColors?.let { colors ->
                            colors.mCurrentColors[TextStyle.COLOR_INDEX_BACKGROUND] = Tokens.canvas.toArgb()
                            colors.mCurrentColors[TextStyle.COLOR_INDEX_FOREGROUND] = Tokens.textPrimary.toArgb()
                            colors.mCurrentColors[TextStyle.COLOR_INDEX_CURSOR] = Tokens.accent.toArgb()
                        }
                        view.post {
                            view.updateSize()
                            view.onScreenUpdated()
                        }
                    }
                }
            )

            if (showStartingOverlay) {
                StartingOverlay(agent = activeSession.agent)
            }
        }

        val ptyState = activeSession?.pty
        when {
            banner != null -> {
                ActionStatusBanner(
                    banner = banner,
                    onGrantStorage = onGrantStorage,
                    onCopyInstallCommand = onCopyInstallCommand,
                    onDismiss = onDismissBanner,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
            ptyState is PtyState.Exited || ptyState is PtyState.SpawnFailed -> {
                ErrorBanner(
                    ptyState = ptyState,
                    onRestart = onRestartSession,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun StartingOverlay(agent: Agent) {
    val agentName = when (agent) {
        Agent.OpenCode -> stringResource(R.string.agent_opencode)
        Agent.ClaudeCode -> stringResource(R.string.agent_claude_code)
        Agent.Gemini -> stringResource(R.string.agent_gemini)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Tokens.canvas),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.starting_agent, agentName),
            style = AgentTypography.mono,
            color = Tokens.textTertiary
        )
    }
}

private fun applyDefaultTerminalPalette() {
    TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_BACKGROUND] = Tokens.canvas.toArgb()
    TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_FOREGROUND] = Tokens.textPrimary.toArgb()
    TerminalColors.COLOR_SCHEME.mDefaultColors[TextStyle.COLOR_INDEX_CURSOR] = Tokens.accent.toArgb()
}

private class AgentTerminalViewClient(
    private val context: Context,
    private val terminalViewProvider: () -> TerminalView,
    private val isSelectedProvider: () -> Boolean,
    private val onTap: () -> Unit
) : TerminalViewClient {

    override fun onScale(scale: Float): Float = scale
    override fun onSingleTapUp(e: MotionEvent) {
        val view = terminalViewProvider()
        view.requestFocus()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
        onTap()
    }

    override fun shouldBackButtonBeMappedToEscape(): Boolean = false
    override fun shouldEnforceCharBasedInput(): Boolean = true
    override fun shouldUseCtrlSpaceWorkaround(): Boolean = false
    override fun isTerminalViewSelected(): Boolean = isSelectedProvider()
    override fun copyModeChanged(copyMode: Boolean) = Unit
    override fun onKeyDown(keyCode: Int, e: KeyEvent, session: TerminalSession): Boolean = false
    override fun onKeyUp(keyCode: Int, e: KeyEvent): Boolean = false
    override fun onLongPress(event: MotionEvent): Boolean = false
    override fun readControlKey(): Boolean = false
    override fun readAltKey(): Boolean = false
    override fun readShiftKey(): Boolean = false
    override fun readFnKey(): Boolean = false
    override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession): Boolean = false

    override fun onEmulatorSet() {
        val view = terminalViewProvider()
        view.mEmulator?.mColors?.let { colors ->
            colors.mCurrentColors[TextStyle.COLOR_INDEX_BACKGROUND] = Tokens.canvas.toArgb()
            colors.mCurrentColors[TextStyle.COLOR_INDEX_FOREGROUND] = Tokens.textPrimary.toArgb()
            colors.mCurrentColors[TextStyle.COLOR_INDEX_CURSOR] = Tokens.accent.toArgb()
        }
    }

    override fun logError(tag: String?, message: String?) = Unit
    override fun logWarn(tag: String?, message: String?) = Unit
    override fun logInfo(tag: String?, message: String?) = Unit
    override fun logDebug(tag: String?, message: String?) = Unit
    override fun logVerbose(tag: String?, message: String?) = Unit
    override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) = Unit
    override fun logStackTrace(tag: String?, e: Exception?) = Unit
}
