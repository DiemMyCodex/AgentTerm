package com.termux.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.Agent
import com.termux.state.VaultProfileUi
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.Tokens

@Composable
fun LauncherSheet(
    recentProjects: List<String>,
    defaultProject: String,
    profiles: List<VaultProfileUi>,
    onPickProjectFolder: () -> Unit,
    onLaunch: (agent: Agent, projectPath: String, profile: VaultProfileUi?) -> Unit,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    val stroke = Tokens.hairlineWidth(density)
    var selectedAgent by remember { mutableStateOf(Agent.OpenCode) }
    var selectedProject by remember(defaultProject) { mutableStateOf(defaultProject) }
    var selectedProfile by remember(profiles) { mutableStateOf<VaultProfileUi?>(profiles.firstOrNull()) }
    var expandProfiles by remember { mutableStateOf(false) }
    val noneLabel = stringResource(R.string.launcher_env_none)

    SheetScaffold(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Tokens.space12)
        ) {
            Text(text = stringResource(R.string.launcher_title), style = AgentTypography.title)
            Text(text = stringResource(R.string.launcher_agent_section), style = AgentTypography.caption, color = Tokens.textTertiary)

            Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                Agent.entries.forEach { agent ->
                    AgentOptionRow(
                        agent = agent,
                        selected = selectedAgent == agent,
                        stroke = stroke,
                        onClick = { selectedAgent = agent }
                    )
                }
            }

            Text(text = stringResource(R.string.launcher_project_section), style = AgentTypography.caption, color = Tokens.textTertiary)
            PickerRow(
                text = selectedProject,
                textStyle = AgentTypography.mono,
                stroke = stroke,
                trailingDescription = stringResource(R.string.launcher_pick_folder),
                onClick = onPickProjectFolder
            )

            if (recentProjects.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Tokens.space4)) {
                    recentProjects.take(3).forEach { path ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = Tokens.actionKeyMin)
                                .clip(RoundedCornerShape(Tokens.radiusChip))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                                    selectedProject = path
                                }
                                .padding(horizontal = Tokens.space8),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = path,
                                style = AgentTypography.monoSmall,
                                color = if (selectedProject == path) Tokens.accent else Tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.StartEllipsis
                            )
                        }
                    }
                }
            }

            Text(text = stringResource(R.string.launcher_env_section), style = AgentTypography.caption, color = Tokens.textTertiary)
            PickerRow(
                text = selectedProfile?.name ?: noneLabel,
                textStyle = AgentTypography.body,
                stroke = stroke,
                trailingDescription = null,
                onClick = { expandProfiles = !expandProfiles }
            )

            if (expandProfiles) {
                InlineProfileList(
                    noneLabel = noneLabel,
                    profiles = profiles,
                    selectedId = selectedProfile?.id,
                    stroke = stroke,
                    onSelect = {
                        selectedProfile = it
                        expandProfiles = false
                    }
                )
            }

            Spacer(modifier = Modifier.height(Tokens.space4))
            SheetPrimaryButton(
                text = stringResource(R.string.launcher_launch),
                onClick = {
                    onLaunch(selectedAgent, selectedProject, selectedProfile)
                    requestDismiss()
                }
            )
        }
    }
}

@Composable
private fun AgentOptionRow(agent: Agent, selected: Boolean, stroke: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Tokens.radiusChip)
    val title = when (agent) {
        Agent.OpenCode -> stringResource(R.string.agent_opencode)
        Agent.ClaudeCode -> stringResource(R.string.agent_claude_code)
        Agent.Agy -> stringResource(R.string.agent_agy)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(Tokens.elevated)
            .border(width = if (selected) 1.dp else stroke, color = if (selected) Tokens.accent else Tokens.hairline, shape = shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Tokens.space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = Lucide.Terminal, contentDescription = null, tint = if (selected) Tokens.textPrimary else Tokens.textSecondary, modifier = Modifier.size(Tokens.iconSize))
        Spacer(modifier = Modifier.width(Tokens.space12))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = AgentTypography.body, color = Tokens.textPrimary)
            Text(text = agent.command, style = AgentTypography.monoSmall, color = Tokens.textTertiary)
        }
        if (selected) {
            Icon(imageVector = Lucide.Check, contentDescription = null, tint = Tokens.accent, modifier = Modifier.size(Tokens.iconSize))
        }
    }
}

@Composable
private fun PickerRow(
    text: String,
    textStyle: androidx.compose.ui.text.TextStyle,
    stroke: androidx.compose.ui.unit.Dp,
    trailingDescription: String?,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(Tokens.radiusChip)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(Tokens.touchTargetMin)
            .clip(shape)
            .background(Tokens.elevated)
            .border(width = stroke, color = Tokens.hairline, shape = shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Tokens.space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, style = textStyle, color = Tokens.textPrimary, maxLines = 1, overflow = TextOverflow.StartEllipsis, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(Tokens.space8))
        Icon(imageVector = Lucide.ChevronRight, contentDescription = trailingDescription, tint = Tokens.textSecondary, modifier = Modifier.size(Tokens.iconSize))
    }
}

@Composable
private fun InlineProfileList(
    noneLabel: String,
    profiles: List<VaultProfileUi>,
    selectedId: String?,
    stroke: androidx.compose.ui.unit.Dp,
    onSelect: (VaultProfileUi?) -> Unit
) {
    val shape = RoundedCornerShape(Tokens.radiusChip)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Tokens.elevated)
            .border(width = stroke, color = Tokens.hairline, shape = shape)
    ) {
        ProfileInlineRow(label = noneLabel, selected = selectedId == null) { onSelect(null) }
        profiles.forEach { profile ->
            ProfileInlineRow(label = profile.name, selected = selectedId == profile.id) { onSelect(profile) }
        }
    }
}

@Composable
private fun ProfileInlineRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Tokens.actionKeyMin)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Tokens.space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = AgentTypography.body, color = if (selected) Tokens.textPrimary else Tokens.textSecondary, modifier = Modifier.weight(1f))
        if (selected) {
            Icon(imageVector = Lucide.Check, contentDescription = null, tint = Tokens.accent, modifier = Modifier.size(16.dp))
        }
    }
}
