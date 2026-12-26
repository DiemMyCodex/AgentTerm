package com.termux.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.termux.R
import com.termux.state.AgentCatalog
import com.termux.state.SessionUi
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.pressSpringScale

@Composable
fun SessionSwitcherSheet(
    sessions: List<SessionUi>,
    activeId: String?,
    onSelectSession: (String) -> Unit,
    onRenameSession: (String, String) -> Unit,
    onRestartSession: (String) -> Unit,
    onDuplicateSession: (String) -> Unit,
    onCloseSession: (String) -> Unit,
    onCloseAll: () -> Unit,
    onOpenLauncher: () -> Unit,
    onDismiss: () -> Unit
) {
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    var renamingId by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }

    SheetScaffold(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Tokens.space12)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.switcher_title, sessions.size),
                    style = AgentTypography.title,
                    color = Tokens.textPrimary
                )
                if (sessions.size > 1) {
                    val closeAllSrc = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = Tokens.actionKeyMin)
                            .pressSpringScale(closeAllSrc)
                            .clickable(
                                interactionSource = closeAllSrc,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    onCloseAll()
                                    requestDismiss()
                                }
                            )
                            .padding(horizontal = Tokens.space8),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.switcher_close_all),
                            style = AgentTypography.label,
                            color = Tokens.statusDead
                        )
                    }
                }
            }

            if (sessions.isEmpty()) {
                Text(
                    text = stringResource(R.string.empty_title),
                    style = AgentTypography.body,
                    color = Tokens.textSecondary
                )
            } else {
                sessions.forEach { session ->
                    val defaultLabel = stringResource(AgentCatalog.labelRes(session.agent))
                    SwitcherSessionCard(
                        session = session,
                        title = session.displayTitle(defaultLabel),
                        active = session.id == activeId,
                        isRenaming = renamingId == session.id,
                        renameText = renameText,
                        stroke = stroke,
                        onRenameTextChange = { renameText = it },
                        onStartRename = {
                            renamingId = session.id
                            renameText = session.customTitle ?: ""
                        },
                        onConfirmRename = {
                            onRenameSession(session.id, renameText.trim())
                            renamingId = null
                        },
                        onCancelRename = { renamingId = null },
                        onSelect = { onSelectSession(session.id); requestDismiss() },
                        onRestart = { onRestartSession(session.id); requestDismiss() },
                        onDuplicate = { onDuplicateSession(session.id); requestDismiss() },
                        onClose = { onCloseSession(session.id) }
                    )
                }
            }

            SheetPrimaryButton(text = stringResource(R.string.cd_new_session), onClick = onOpenLauncher)
        }
    }
}
