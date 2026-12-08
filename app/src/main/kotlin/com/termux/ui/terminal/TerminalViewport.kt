package com.termux.ui.terminal

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import com.termux.R
import com.termux.shared.termux.extrakeys.ExtraKeysView
import com.termux.state.Agent
import com.termux.state.BannerState
import com.termux.state.CtrlKeyController
import com.termux.state.GlassSettingsStore
import com.termux.state.PtySpawner
import com.termux.state.PtyState
import com.termux.state.SessionUi
import com.termux.terminal.TerminalSession
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.viewportFill
import com.termux.view.TerminalView

class TerminalViewportHolder {
    var view: TerminalView? = null
    var extraKeysView: ExtraKeysView? = null
    var attachedSessionId: String? = null
    var appliedFontPx: Int = -1
    var appliedImeComposing: Boolean? = null
    var onTap: () -> Unit = {}
    val ctrlKeys = CtrlKeyController()

    fun sendSlash(fallback: () -> Unit) {
        val target = view
        if (target == null) {
            fallback()
            return
        }
        val ctrl = ctrlKeys.readAndConsume()
        target.inputCodePoint(TerminalView.KEY_EVENT_SOURCE_SOFT_KEYBOARD, '/'.code, ctrl, false)
    }

    fun sendArrow(direction: PtySpawner.ArrowDirection, fallback: () -> Unit) {
        val session = view?.currentSession
        if (session == null) {
            fallback()
            return
        }
        PtySpawner.sendArrow(session, direction, ctrlKeys.readAndConsume())
    }
}

@Composable
fun TerminalViewport(
    activeSession: SessionUi?,
    terminalSession: TerminalSession?,
    fontSizeSp: Int,
    onFontSizeChange: (Int) -> Unit,
    imeComposingEnabled: Boolean = true,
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
    val glass = LocalGlassTheme.current
    val sheetOpenState by rememberUpdatedState(isSheetOpen)
    val fontSizeState by rememberUpdatedState(fontSizeSp)
    val onFontSizeChangeState by rememberUpdatedState(onFontSizeChange)
    val imeComposingState by rememberUpdatedState(imeComposingEnabled)
    val clampedSp = fontSizeSp.coerceIn(GlassSettingsStore.MIN_FONT_SP, GlassSettingsStore.MAX_FONT_SP)
    val fontSizePx = remember(clampedSp, density) {
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            clampedSp.toFloat(),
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
            .background(glass.viewportFill())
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
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setTerminalViewClient(
                            AgentTerminalViewClient(
                                context = ctx,
                                terminalView = this,
                                holder = holder,
                                fontSizeSpProvider = { fontSizeState },
                                onFontSizeChange = { onFontSizeChangeState(it) },
                                isSelectedProvider = { !sheetOpenState },
                                imeComposingProvider = { imeComposingState }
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
                        holder.appliedImeComposing = imeComposingState
                        onBindView(this)
                    }
                },
                update = { view ->
                    holder.view = view
                    holder.onTap = onTerminalTapped
                    onBindView(view)
                    if (holder.appliedImeComposing != imeComposingState) {
                        holder.appliedImeComposing = imeComposingState
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.restartInput(view)
                    }
                    if (holder.appliedFontPx != fontSizePx) {
                        view.setTextSize(fontSizePx)
                        holder.appliedFontPx = fontSizePx
                    }
                    if (holder.attachedSessionId != activeId || view.currentSession !== terminalSession) {
                        holder.attachedSessionId = activeId
                        view.attachSession(terminalSession)
                        applySessionPalette(terminalSession.emulator?.mColors)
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
    val glass = LocalGlassTheme.current
    val agentName = when (agent) {
        Agent.OpenCode -> stringResource(R.string.agent_opencode)
        Agent.ClaudeCode -> stringResource(R.string.agent_claude_code)
        Agent.Agy -> stringResource(R.string.agent_agy)
        Agent.Shell -> stringResource(R.string.agent_shell)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.viewportFill()),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.starting_agent, agentName),
            style = AgentTypography.mono,
            color = Tokens.textTertiary
        )
    }
}
