package com.termux.ui.actionbar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.SnippetItem
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.pressSpringScale

@Composable
fun SnippetsSection(
    snippets: List<SnippetItem>,
    enabled: Boolean,
    onRunSnippet: (SnippetItem) -> Unit,
    onAddSnippet: (label: String, command: String) -> Unit,
    onDeleteSnippet: (String) -> Unit
) {
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val chipShape = RoundedCornerShape(glass.chipRadius())
    var adding by remember { mutableStateOf(false) }
    var managing by remember { mutableStateOf(false) }
    var labelInput by remember { mutableStateOf("") }
    var cmdInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(Tokens.space8)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.tray_snippets_title),
                style = AgentTypography.caption,
                color = Tokens.textTertiary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                if (snippets.isNotEmpty() && !adding) {
                    TrayMiniAction(
                        text = stringResource(if (managing) R.string.tray_done else R.string.tray_edit),
                        onClick = { managing = !managing }
                    )
                }
                TrayMiniAction(
                    text = stringResource(if (adding) R.string.vault_cancel else R.string.tray_add),
                    highlight = !adding,
                    onClick = {
                        adding = !adding
                        managing = false
                    }
                )
            }
        }

        if (adding) {
            OutlinedTextField(
                value = labelInput,
                onValueChange = { labelInput = it },
                label = { Text(stringResource(R.string.snippet_label_hint)) },
                singleLine = true,
                textStyle = AgentTypography.body,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = cmdInput,
                onValueChange = { cmdInput = it },
                label = { Text(stringResource(R.string.snippet_command_hint)) },
                singleLine = true,
                textStyle = AgentTypography.monoSmall,
                modifier = Modifier.fillMaxWidth()
            )
            val saveSrc = remember { MutableInteractionSource() }
            val canSave = labelInput.isNotBlank() && cmdInput.isNotBlank()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = Tokens.actionKeyMin)
                    .pressSpringScale(saveSrc, enabled = canSave)
                    .glassThinSurface(glass = glass, shape = chipShape, solidStroke = stroke, selected = canSave)
                    .clickable(
                        enabled = canSave,
                        interactionSource = saveSrc,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            onAddSnippet(labelInput.trim(), cmdInput.trim())
                            labelInput = ""
                            cmdInput = ""
                            adding = false
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.vault_save),
                    style = AgentTypography.label,
                    color = if (canSave) glass.accent.primary else Tokens.textTertiary
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Tokens.space8)) {
                items(snippets, key = { it.id }) { item ->
                    val src = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = Tokens.actionKeyMin)
                            .pressSpringScale(src, enabled = enabled || managing)
                            .glassThinSurface(glass = glass, shape = chipShape, solidStroke = stroke)
                            .clickable(
                                enabled = enabled || managing,
                                interactionSource = src,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    if (managing) onDeleteSnippet(item.id) else onRunSnippet(item)
                                }
                            )
                            .padding(horizontal = Tokens.space12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.label,
                            style = AgentTypography.monoSmall,
                            color = if (managing) Tokens.statusDead else Tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (managing) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = stringResource(R.string.vault_delete),
                                tint = Tokens.statusDead,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrayMiniAction(text: String, onClick: () -> Unit, highlight: Boolean = false) {
    val glass = LocalGlassTheme.current
    val src = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 32.dp)
            .pressSpringScale(src)
            .semantics { contentDescription = text }
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = AgentTypography.caption,
            color = if (highlight) glass.accent.primary else Tokens.textSecondary
        )
    }
}
