package com.termux.ui.terminal

import android.graphics.Typeface
import android.util.TypedValue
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
import com.termux.state.AccentPreset
import com.termux.state.Agent
import com.termux.state.AgentCatalog
import com.termux.state.BannerState
import com.termux.state.CtrlKeyController
import com.termux.state.GlassSettingsStore
import com.termux.state.PtySpawner
import com.termux.state.PtyState
import com.termux.state.SessionUi
import com.termux.state.TerminalScheme
import com.termux.terminal.TerminalSession
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.breathingPulse
import com.termux.ui.theme.viewportFill
import com.termux.view.TerminalView

class TerminalViewportHolder {
    var view: TerminalView? = null
    var extraKeysView: ExtraKeysView? = null
    var attachedSessionId: String? = null
    var appliedFontPx: Int = -1
    var appliedThemeKey: String = ""
    var terminalScheme: TerminalScheme = TerminalScheme.Obsidian
    var accentPreset: AccentPreset = AccentPreset.Cobalt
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
    isSheetOpen: Boolean,
    banner: BannerState?,
    recentProjects: List<String>,
    homePath: String,
    installedAgents: Map<Agent, Boolean>,
    holder: TerminalViewportHolder,
    onBindView: (TerminalView) -> Unit,
    onUnbindView: (TerminalView) -> Unit,
    onQuickLaunchAgent: (Agent, String) -> Unit,
    onLaunchAgent: () -> Unit,
    onRestartSession: () -> Unit,
    onGrantStorage: () -> Unit,
    onFixBattery: () -> Unit = {},
    onRunInstallCommand: (String) -> Unit,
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
    val themeKey = "${glass.terminalScheme.name}:${glass.accentPreset.name}"

    holder.terminalScheme = glass.terminalScheme
    holder.accentPreset = glass.accentPreset

    DisposableEffect(Unit) {
        onDispose { holder.view?.let(onUnbindView) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.viewportFill())
    ) {
        if (activeSession == null || terminalSession == null) {
            EmptyState(
                recentProjects = recentProjects,
                homePath = homePath,
                installedAgents = installedAgents,
                onQuickLaunchAgent = onQuickLaunchAgent,
                onLaunchAgent = onLaunchAgent
            )
        } else {
            val activeId = activeSession.id
            val showStartingOverlay = activeSession.pty is PtyState.Starting

            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Tokens.space8),
                factory = { ctx ->
                    applyDefaultTerminalPalette(glass.terminalScheme, glass.accentPreset)
                    TerminalView(ctx, null).apply {
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setTerminalViewClient(
                            AgentTerminalViewClient(
                                context = ctx,
                                terminalView = this,
                                holder = holder,
                                fontSizeSpProvider = { fontSizeState },
                                onFontSizeChange = { onFontSizeChangeState(it) },
                                isSelectedProvider = { !sheetOpenState }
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
                        holder.appliedThemeKey = themeKey
                        onBindView(this)
                    }
                },
                update = { view ->
                    holder.view = view
                    holder.onTap = onTerminalTapped
                    onBindView(view)
                    if (holder.appliedFontPx != fontSizePx) {
                        view.setTextSize(fontSizePx)
                        holder.appliedFontPx = fontSizePx
                    }
                    val needsAttach = holder.attachedSessionId != activeId || view.currentSession !== terminalSession
                    if (needsAttach) {
                        holder.attachedSessionId = activeId
                        view.attachSession(terminalSession)
                    }
                    if (needsAttach || holder.appliedThemeKey != themeKey) {
                        holder.appliedThemeKey = themeKey
                        applyDefaultTerminalPalette(glass.terminalScheme, glass.accentPreset)
                        applySessionPalette(terminalSession.emulator?.mColors, glass.terminalScheme, glass.accentPreset)
                        view.post {
                            if (needsAttach) view.updateSize()
                            view.onScreenUpdated()
                            view.invalidate()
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
                    onFixBattery = onFixBattery,
                    onRunInstallCommand = onRunInstallCommand,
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
    val agentName = stringResource(AgentCatalog.labelRes(agent))
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glass.viewportFill()),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.starting_agent, agentName),
            style = AgentTypography.mono,
            color = Tokens.textTertiary,
            modifier = Modifier.breathingPulse(active = true, minAlpha = 0.45f, maxScale = 1.03f)
        )
    }
}
