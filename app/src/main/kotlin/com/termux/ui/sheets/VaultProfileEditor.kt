package com.termux.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.termux.R
import com.termux.state.VaultProfileUi
import com.termux.state.VaultRepository
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface

@Composable
fun VaultProfileEditor(
    initial: VaultProfileUi?,
    onSave: (name: String, baseUrl: String, apiKey: String) -> Unit,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val btnShape = RoundedCornerShape(glass.chipRadius())
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var baseUrl by remember(initial) { mutableStateOf(initial?.baseUrl ?: "https://api.openai.com") }
    var apiKey by remember(initial) { mutableStateOf(initial?.apiKey ?: "") }

    val containerColor = if (glass.isGlass) Tokens.glassThinFill else Tokens.elevated
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = containerColor,
        unfocusedContainerColor = containerColor,
        focusedTextColor = Tokens.textPrimary,
        unfocusedTextColor = Tokens.textPrimary,
        focusedBorderColor = Tokens.accent,
        unfocusedBorderColor = if (glass.isGlass) Tokens.glassThinRim else Tokens.hairline
    )

    Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.vault_profile_name), style = AgentTypography.caption) },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text(stringResource(R.string.vault_base_url), style = AgentTypography.caption) },
            singleLine = true,
            textStyle = AgentTypography.mono,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text(stringResource(R.string.vault_api_key), style = AgentTypography.caption) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            textStyle = AgentTypography.mono,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        val canSave = name.isNotBlank() &&
            VaultRepository.isValidHttpUrl(baseUrl) &&
            (apiKey.isNotBlank() || VaultRepository.isLocalEndpoint(baseUrl))
        Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
            SheetPrimaryButton(
                text = stringResource(R.string.vault_save),
                enabled = canSave,
                onClick = { onSave(name.trim(), baseUrl.trim(), apiKey.trim()) },
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .height(Tokens.touchTargetMin)
                    .glassThinSurface(glass = glass, shape = btnShape, solidStroke = stroke)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onCancel
                    )
                    .padding(horizontal = Tokens.space16),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.vault_cancel),
                    style = AgentTypography.label,
                    color = Tokens.textSecondary
                )
            }
            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .size(Tokens.touchTargetMin)
                        .glassThinSurface(glass = glass, shape = btnShape, solidStroke = stroke)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onDelete
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Trash,
                        contentDescription = stringResource(R.string.vault_delete),
                        tint = Tokens.statusDead,
                        modifier = Modifier.size(Tokens.iconSize)
                    )
                }
            }
        }
    }
}
