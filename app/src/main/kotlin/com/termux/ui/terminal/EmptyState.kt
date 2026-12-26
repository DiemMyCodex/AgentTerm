package com.termux.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.BuildConfig
import com.termux.R
import com.termux.state.Agent
import com.termux.state.AgentCatalog
import com.termux.ui.icons.AgentIcons
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.cardRadius
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.launchFill
import com.termux.ui.theme.onAccentColor
import com.termux.ui.theme.pressSpringScale
import com.termux.ui.theme.staggeredEntrance
import com.termux.ui.theme.topHighlight

@Composable
fun EmptyState(
    recentProjects: List<String>,
    homePath: String,
    installedAgents: Map<Agent, Boolean>,
    onQuickLaunchAgent: (Agent, String) -> Unit,
    onLaunchAgent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val defaultDir = recentProjects.firstOrNull() ?: homePath
    val agents = Agent.entries

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Tokens.space16, vertical = Tokens.space20),
        verticalArrangement = Arrangement.spacedBy(Tokens.space16)
    ) {
        Column(
            modifier = Modifier.staggeredEntrance(index = 0, key = "header"),
            verticalArrangement = Arrangement.spacedBy(Tokens.space4)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Tokens.space8)
            ) {
                Text(
                    text = stringResource(R.string.application_name),
                    style = AgentTypography.title,
                    color = Tokens.textPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(glass.accent.softFill)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = AgentTypography.monoMicro,
                        color = glass.accent.primary
                    )
                }
            }
            Text(
                text = stringResource(R.string.empty_subtitle),
                style = AgentTypography.body,
                color = Tokens.textSecondary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
            Text(
                text = stringResource(R.string.dashboard_quick_launch),
                style = AgentTypography.caption,
                color = Tokens.textTertiary
            )
            val rows = agents.chunked(2)
            rows.forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Tokens.space8)
                ) {
                    pair.forEachIndexed { colIdx, agent ->
                        val targetDir = if (agent == Agent.Shell && homePath.isNotEmpty()) homePath else defaultDir
                        AgentLaunchCard(
                            agent = agent,
                            installed = installedAgents[agent],
                            stroke = stroke,
                            modifier = Modifier
                                .weight(1f)
                                .staggeredEntrance(index = rowIdx * 2 + colIdx + 1, key = agent),
                            onClick = { onQuickLaunchAgent(agent, targetDir) }
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (recentProjects.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                Text(
                    text = stringResource(R.string.launcher_recent_projects),
                    style = AgentTypography.caption,
                    color = Tokens.textTertiary
                )
                val cardShape = RoundedCornerShape(glass.cardRadius())
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassThinSurface(glass = glass, shape = cardShape, solidStroke = stroke)
                        .padding(vertical = Tokens.space4)
                ) {
                    recentProjects.take(3).forEach { path ->
                        RecentDirRow(path = path, onClick = { onQuickLaunchAgent(Agent.Shell, path) })
                    }
                }
            }
        }

        val btnSource = remember { MutableInteractionSource() }
        val btnShape = RoundedCornerShape(glass.chipRadius())
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Tokens.touchTargetMin)
                .pressSpringScale(btnSource)
                .clip(btnShape)
                .background(glass.launchFill())
                .let { if (glass.isGlass) it.topHighlight(Tokens.glassThinHighlight) else it }
                .clickable(
                    interactionSource = btnSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onLaunchAgent
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Tokens.space8)
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = null,
                    tint = glass.onAccentColor(),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.action_open_launcher),
                    style = AgentTypography.label,
                    color = glass.onAccentColor()
                )
            }
        }
    }
}

@Composable
private fun AgentLaunchCard(
    agent: Agent,
    installed: Boolean?,
    stroke: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTheme.current
    val shape = RoundedCornerShape(glass.cardRadius())
    val source = remember { MutableInteractionSource() }
    val agentTint = Tokens.agentColor(agent)
    val badgeColor = when (installed) {
        true -> Tokens.statusAlive
        false -> Tokens.statusWarn
        null -> Tokens.textTertiary
    }
    val badgeText = when (installed) {
        true -> stringResource(R.string.agent_status_installed)
        false -> stringResource(R.string.agent_status_missing)
        null -> AgentCatalog.shortTag(agent)
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 84.dp)
            .pressSpringScale(source)
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(Tokens.space12),
        verticalArrangement = Arrangement.spacedBy(Tokens.space8)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(agentTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AgentIcons.forAgent(agent),
                    contentDescription = null,
                    tint = agentTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(AgentCatalog.labelRes(agent)),
                style = AgentTypography.label,
                color = Tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badgeText,
                style = AgentTypography.monoMicro,
                color = badgeColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecentDirRow(path: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Tokens.actionKeyMin)
            .pressSpringScale(source)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Tokens.space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = AgentIcons.Folder,
            contentDescription = null,
            tint = Tokens.textTertiary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(Tokens.space8))
        Text(
            text = path,
            style = AgentTypography.monoSmall,
            color = Tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis
        )
    }
}
