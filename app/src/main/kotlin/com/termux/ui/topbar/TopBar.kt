package com.termux.ui.topbar

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.termux.ui.icons.AgentIcons
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chromeBorder
import com.termux.ui.theme.glassChromeBar
import com.termux.ui.theme.pressSpringScale

@Composable
fun TopBar(
    sessions: List<SessionUi>,
    activeId: String?,
    onSelectSession: (String) -> Unit,
    onCloseSession: (String) -> Unit,
    onOpenLauncher: () -> Unit,
    onOpenSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickLaunchShell: () -> Unit = {},
    needsBatteryAttention: Boolean = false
) {
    val density = LocalDensity.current
    val glass = LocalGlassTheme.current
    val view = LocalView.current
    val stroke = Tokens.hairlineWidth(density)
    val newSessionDesc = stringResource(R.string.cd_new_session)
    val switcherDesc = stringResource(R.string.cd_session_switcher)
    val settingsDesc = stringResource(R.string.cd_open_settings)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Tokens.topBarHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sessions.isEmpty()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Tokens.screenHorizontal),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Tokens.space8)
                ) {
                    Icon(
                        imageVector = Lucide.Terminal,
                        contentDescription = null,
                        tint = glass.accent.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.application_name),
                        style = AgentTypography.label,
                        color = Tokens.textPrimary
                    )
                }
            } else {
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
            }

            TopBarActionButton(
                icon = AgentIcons.Layers,
                description = switcherDesc,
                badgeCount = if (sessions.isNotEmpty()) sessions.size else null,
                onClick = onOpenSwitcher
            )

            TopBarActionButton(
                icon = Lucide.Plus,
                description = newSessionDesc,
                onClick = onOpenLauncher,
                onLongClick = {
                    HapticCompat.confirm(view)
                    onQuickLaunchShell()
                }
            )

            TopBarActionButton(
                icon = AgentIcons.Sliders,
                description = settingsDesc,
                showWarnDot = needsBatteryAttention,
                onClick = onOpenSettings
            )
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
private fun TopBarActionButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    tint: Color = Tokens.textSecondary,
    badgeCount: Int? = null,
    showWarnDot: Boolean = false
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
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(Tokens.iconSize)
        )
        if (badgeCount != null && badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Tokens.elevated)
                    .border(0.5.dp, Tokens.glassThinRim, RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    style = AgentTypography.monoMicro,
                    color = Tokens.textPrimary
                )
            }
        }
        if (showWarnDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 11.dp, end = 10.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Tokens.statusWarn)
            )
        }
    }
}
