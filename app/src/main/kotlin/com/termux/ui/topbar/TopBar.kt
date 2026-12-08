package com.termux.ui.topbar

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.Agent
import com.termux.state.SessionUi
import com.termux.ui.icons.Lucide
import com.termux.ui.sheets.isAnimatorEnabled
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.MotionTokens
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chromeBorder
import com.termux.ui.theme.glassChromeBar
import com.termux.ui.theme.pressSpringScale

@Composable
fun TopBar(
    sessions: List<SessionUi>,
    activeId: String?,
    metricsText: String?,
    onSelectSession: (String) -> Unit,
    onCloseSession: (String) -> Unit,
    onOpenLauncher: () -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickLaunchShell: () -> Unit = {},
    keepAliveEnabled: Boolean = true,
    wakeLockHeld: Boolean = false,
    batteryUnrestricted: Boolean = true,
    onShieldClick: () -> Unit = onOpenVault
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val view = LocalView.current
    val stroke = Tokens.hairlineWidth(density)
    val animate = remember(context) { isAnimatorEnabled(context) }
    val newSessionDesc = stringResource(R.string.cd_new_session)
    val vaultDesc = stringResource(R.string.cd_open_vault)
    val shieldDesc = stringResource(R.string.cd_keep_alive_shield)
    val shieldTint = when {
        !keepAliveEnabled -> Tokens.textTertiary
        !batteryUnrestricted -> Tokens.statusWarn
        wakeLockHeld -> Tokens.statusAlive
        else -> Tokens.accent
    }
    val ordinals = remember(sessions) {
        val seen = mutableMapOf<Agent, Int>()
        sessions.associate { session ->
            val next = (seen[session.agent] ?: 0) + 1
            seen[session.agent] = next
            session.id to next
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassChromeBar(glass)
            .statusBarsPadding()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val showMetrics = metricsText != null && maxWidth >= 400.dp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Tokens.topBarHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = Tokens.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(Tokens.space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(sessions, key = { it.id }) { session ->
                        SessionPill(
                            session = session,
                            active = session.id == activeId,
                            onSelect = { onSelectSession(session.id) },
                            onClose = { onCloseSession(session.id) },
                            index = ordinals[session.id] ?: 1
                        )
                    }
                }

                if (showMetrics && metricsText != null) {
                    Text(
                        text = metricsText,
                        style = AgentTypography.caption,
                        color = Tokens.textTertiary,
                        modifier = Modifier.padding(end = Tokens.space8)
                    )
                }

                TopBarIconButton(
                    icon = if (keepAliveEnabled && !batteryUnrestricted) Lucide.ShieldAlert else Lucide.Shield,
                    description = shieldDesc,
                    tint = shieldTint,
                    animateIconSwap = animate,
                    onClick = onShieldClick
                )

                TopBarIconButton(
                    icon = Lucide.Key,
                    description = vaultDesc,
                    onClick = onOpenVault
                )

                TopBarIconButton(
                    icon = Lucide.Plus,
                    description = newSessionDesc,
                    onClick = onOpenLauncher,
                    onLongClick = {
                        HapticCompat.confirm(view)
                        onQuickLaunchShell()
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (glass.isGlass) 1.dp else stroke)
                .background(glass.chromeBorder())
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopBarIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    tint: Color = Tokens.textSecondary,
    animateIconSwap: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val clickMod = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClick = onClick,
            onLongClick = onLongClick
        )
    } else {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClick = onClick
        )
    }
    Box(
        modifier = Modifier
            .size(Tokens.touchTargetMin)
            .pressSpringScale(interaction)
            .semantics { contentDescription = description }
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = icon to tint,
            animationSpec = if (animateIconSwap) tween(160, easing = MotionTokens.easeOut) else snap(),
            label = "topBarIconSwap"
        ) { (currentIcon, currentTint) ->
            Icon(
                imageVector = currentIcon,
                contentDescription = null,
                tint = currentTint,
                modifier = Modifier.size(Tokens.iconSize)
            )
        }
    }
}
