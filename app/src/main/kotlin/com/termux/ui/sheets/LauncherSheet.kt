package com.termux.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.termux.R
import com.termux.state.Agent
import com.termux.state.AgentCatalog
import com.termux.state.GlassSettingsStore
import com.termux.state.VaultProfileUi
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.pressSpringScale
import com.termux.ui.theme.staggeredEntrance

@Composable
fun LauncherSheet(
    recentProjects: List<String>,
    defaultProject: String,
    homePath: String = "",
    initialAgent: Agent = Agent.OpenCode,
    initialProfileId: String? = null,
    installedAgents: Map<Agent, Boolean> = emptyMap(),
    profiles: List<VaultProfileUi>,
    onPickProjectFolder: () -> Unit,
    onCopyInstallCommand: (String) -> Unit = {},
    onLaunch: (agent: Agent, projectPath: String, profile: VaultProfileUi?) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    var selectedAgent by remember(initialAgent) { mutableStateOf(initialAgent) }
    var customProjectPicked by remember { mutableStateOf(false) }
    var selectedProject by remember(defaultProject) { mutableStateOf(defaultProject) }
    var selectedProfile by remember(profiles, initialProfileId) {
        val resolved = when (initialProfileId) {
            null -> profiles.firstOrNull()
            GlassSettingsStore.PROFILE_NONE -> null
            else -> profiles.firstOrNull { it.id == initialProfileId } ?: profiles.firstOrNull()
        }
        mutableStateOf(resolved)
    }
    var expandProfiles by remember { mutableStateOf(false) }
    val noneLabel = stringResource(R.string.launcher_env_none)
    val selectedMissingCmd = if (installedAgents[selectedAgent] == false) {
        AgentCatalog.installCommandOrNull(selectedAgent)
    } else {
        null
    }

    SheetScaffold(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Tokens.space12)
        ) {
            Text(text = stringResource(R.string.launcher_title), style = AgentTypography.title)
            Text(
                text = stringResource(R.string.launcher_agent_section),
                style = AgentTypography.caption,
                color = Tokens.textTertiary
            )

            Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                Agent.entries.forEachIndexed { idx, agent ->
                    AgentOptionRow(
                        agent = agent,
                        selected = selectedAgent == agent,
                        installed = installedAgents[agent],
                        stroke = stroke,
                        modifier = Modifier.staggeredEntrance(index = idx, key = agent),
                        onClick = {
                            selectedAgent = agent
                            if (!customProjectPicked) {
                                selectedProject = if (agent == Agent.Shell && homePath.isNotEmpty()) {
                                    homePath
                                } else {
                                    defaultProject
                                }
                            }
                        }
                    )
                }
            }

            if (selectedMissingCmd != null) {
                val copySrc = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = Tokens.actionKeyMin)
                        .pressSpringScale(copySrc)
                        .glassThinSurface(glass = glass, shape = RoundedCornerShape(glass.chipRadius()), solidStroke = stroke)
                        .clickable(
                            interactionSource = copySrc,
                            indication = null,
                            role = Role.Button,
                            onClick = { onCopyInstallCommand(selectedMissingCmd) }
                        )
                        .padding(horizontal = Tokens.space12, vertical = Tokens.space8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedMissingCmd,
                        style = AgentTypography.monoMicro,
                        color = Tokens.statusWarn,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.action_copy_install),
                        style = AgentTypography.caption,
                        color = glass.accent.primary
                    )
                }
            }

            Text(
                text = stringResource(R.string.launcher_project_section),
                style = AgentTypography.caption,
                color = Tokens.textTertiary
            )
            PickerRow(
                text = selectedProject,
                textStyle = AgentTypography.mono,
                stroke = stroke,
                trailingDescription = stringResource(R.string.launcher_pick_folder),
                onClick = {
                    customProjectPicked = true
                    onPickProjectFolder()
                }
            )

            if (recentProjects.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Tokens.space4)) {
                    recentProjects.take(3).forEach { path ->
                        RecentProjectRow(
                            path = path,
                            selected = selectedProject == path,
                            onClick = {
                                customProjectPicked = true
                                selectedProject = path
                            }
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.launcher_env_section),
                style = AgentTypography.caption,
                color = Tokens.textTertiary
            )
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
private fun RecentProjectRow(path: String, selected: Boolean, onClick: () -> Unit) {
    val glass = LocalGlassTheme.current
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Tokens.actionKeyMin)
            .pressSpringScale(source)
            .clip(RoundedCornerShape(Tokens.radiusChip))
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Tokens.space8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = path,
            style = AgentTypography.monoSmall,
            color = if (selected) glass.accent.primary else Tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis
        )
    }
}
