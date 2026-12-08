package com.termux.ui.sheets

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.GlassMode
import com.termux.state.VaultProfileUi
import com.termux.state.VaultScreenState
import com.termux.state.VaultTestStatus
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.cardRadius
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface

@Composable
fun VaultSheet(
    state: VaultScreenState,
    glassMode: GlassMode,
    onSelectGlassMode: (GlassMode) -> Unit,
    imeComposingEnabled: Boolean = true,
    onToggleImeComposing: (Boolean) -> Unit = {},
    onRetryLoad: () -> Unit,
    onTestProfile: (VaultProfileUi) -> Unit,
    onSaveProfile: (id: String?, name: String, baseUrl: String, apiKey: String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingProfile by remember { mutableStateOf<VaultProfileUi?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    SheetScaffold(secureWindow = true, onDismiss = onDismiss) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Tokens.space12)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.vault_title),
                    style = AgentTypography.title,
                    color = Tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (!isCreating && editingProfile == null && state.profiles.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(Tokens.touchTargetMin)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { isCreating = true }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Plus,
                            contentDescription = stringResource(R.string.vault_add_profile),
                            tint = Tokens.textSecondary,
                            modifier = Modifier.size(Tokens.iconSize)
                        )
                    }
                }
            }

            when {
                state.isLoading -> StaticSkeletonList()
                state.loadError != null -> VaultErrorView(error = state.loadError, onRetry = onRetryLoad)
                isCreating || editingProfile != null -> {
                    VaultProfileEditor(
                        initial = editingProfile,
                        onSave = { name, url, key ->
                            onSaveProfile(editingProfile?.id, name, url, key)
                            isCreating = false
                            editingProfile = null
                        },
                        onDelete = editingProfile?.let { prof ->
                            {
                                onDeleteProfile(prof.id)
                                editingProfile = null
                            }
                        },
                        onCancel = {
                            isCreating = false
                            editingProfile = null
                        }
                    )
                }
                state.profiles.isEmpty() -> {
                    Text(
                        text = stringResource(R.string.vault_empty),
                        style = AgentTypography.body,
                        color = Tokens.textSecondary
                    )
                    SheetPrimaryButton(
                        text = stringResource(R.string.vault_add_profile),
                        onClick = { isCreating = true }
                    )
                }
                else -> {
                    state.profiles.forEach { profile ->
                        VaultProfileCard(
                            profile = profile,
                            testStatus = state.testStatusById[profile.id] ?: VaultTestStatus.Idle,
                            onTest = { onTestProfile(profile) },
                            onEdit = { editingProfile = profile }
                        )
                    }
                }
            }

            if (!isCreating && editingProfile == null) {
                Spacer(modifier = Modifier.height(Tokens.space4))
                OptionRowSelector(
                    title = stringResource(R.string.vault_glass_section),
                    options = listOf(
                        GlassMode.On to stringResource(R.string.glass_on),
                        GlassMode.Reduced to stringResource(R.string.glass_reduced),
                        GlassMode.Off to stringResource(R.string.glass_off)
                    ),
                    selected = glassMode,
                    onSelect = onSelectGlassMode
                )
                OptionRowSelector(
                    title = stringResource(R.string.vault_ime_section),
                    options = listOf(
                        true to stringResource(R.string.ime_telex_on),
                        false to stringResource(R.string.ime_raw_off)
                    ),
                    selected = imeComposingEnabled,
                    onSelect = onToggleImeComposing
                )
            }
        }
    }
}

@Composable
private fun <T> OptionRowSelector(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val chipShape = RoundedCornerShape(glass.chipRadius())
    Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
        Text(
            text = title,
            style = AgentTypography.caption,
            color = Tokens.textTertiary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
            options.forEach { (value, label) ->
                val isSelected = selected == value
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = Tokens.actionKeyMin)
                        .glassThinSurface(glass = glass, shape = chipShape, solidStroke = stroke, selected = isSelected)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(value) }
                        )
                        .padding(horizontal = Tokens.space8),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = AgentTypography.label,
                        color = if (isSelected) Tokens.textPrimary else Tokens.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun StaticSkeletonList() {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val cardShape = RoundedCornerShape(glass.cardRadius())
    Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
        repeat(2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .glassThinSurface(glass = glass, shape = cardShape, solidStroke = stroke)
            )
        }
    }
}

@Composable
private fun VaultErrorView(error: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
        Text(
            text = error,
            style = AgentTypography.label,
            color = Tokens.statusDead
        )
        SheetPrimaryButton(text = stringResource(R.string.vault_retry), onClick = onRetry)
    }
}
