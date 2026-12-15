package com.termux.ui.sheets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.VaultProfileUi
import com.termux.state.VaultTestStatus
import com.termux.ui.icons.Lucide
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.HapticCompat
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.cardRadius
import com.termux.ui.theme.glassThinSurface
import com.termux.ui.theme.pressSpringScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultProfileCard(
    profile: VaultProfileUi,
    testStatus: VaultTestStatus,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalGlassTheme.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val animate = remember(context) { isAnimatorEnabled(context) }
    val shape = RoundedCornerShape(glass.cardRadius())

    var revealed by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val testInteraction = remember { MutableInteractionSource() }
    val testPressed by testInteraction.collectIsPressedAsState()
    val testScale by animateFloatAsState(
        targetValue = if (testPressed && testStatus !is VaultTestStatus.Testing) Tokens.PRESS_SCALE else 1f,
        animationSpec = if (animate) tween(90, easing = FastOutSlowInEasing) else snap(),
        label = "testScale"
    )
    val labelSpec = if (animate) tween<Float>(120, easing = FastOutSlowInEasing) else snap()

    LaunchedEffect(revealed) {
        if (revealed) {
            delay(3000L)
            revealed = false
        }
    }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1200L)
            copied = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassThinSurface(glass = glass, shape = shape, solidStroke = stroke)
            .padding(Tokens.space12),
        verticalArrangement = Arrangement.spacedBy(Tokens.space8)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = profile.name, style = AgentTypography.label, color = Tokens.textPrimary)
                Text(text = profile.baseUrl, style = AgentTypography.monoSmall, color = Tokens.textTertiary)
            }
            val editSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.actionKeyMin)
                    .pressSpringScale(editSource)
                    .semantics { contentDescription = context.getString(R.string.cd_edit) }
                    .clickable(interactionSource = editSource, indication = null, role = Role.Button, onClick = onEdit),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Pencil,
                    contentDescription = null,
                    tint = Tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            val hasKey = profile.apiKey.isNotEmpty()
            val keyLabel = when {
                !hasKey -> stringResource(R.string.vault_no_key)
                revealed -> profile.apiKey
                else -> profile.maskedKey
            }
            Text(
                text = keyLabel,
                style = AgentTypography.mono.copy(fontFeatureSettings = "tnum"),
                color = if (hasKey) Tokens.textSecondary else Tokens.textTertiary,
                modifier = Modifier
                    .weight(1f)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = {
                            if (hasKey) {
                                HapticCompat.longPress(view)
                                revealed = true
                            }
                        }
                    )
            )
            if (hasKey) {
                val copySource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.actionKeyMin)
                        .pressSpringScale(copySource)
                        .semantics { contentDescription = context.getString(R.string.cd_copy) }
                        .clickable(interactionSource = copySource, indication = null, role = Role.Button) {
                            copySensitiveKey(context, profile.apiKey)
                            copied = true
                            scope.launch {
                                delay(30_000L)
                                clearClipboardIfMatching(context, profile.apiKey)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(targetState = copied, animationSpec = labelSpec, label = "copyIcon") { isCopied ->
                        Icon(
                            imageVector = if (isCopied) Lucide.Check else Lucide.Copy,
                            contentDescription = null,
                            tint = if (isCopied) Tokens.statusAlive else Tokens.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.actionKeyMin)
                    .graphicsLayer {
                        scaleX = testScale
                        scaleY = testScale
                    }
                    .clip(shape)
                    .clickable(
                        enabled = testStatus !is VaultTestStatus.Testing,
                        interactionSource = testInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onTest
                    )
                    .padding(horizontal = Tokens.space8),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(targetState = testStatus, animationSpec = labelSpec, label = "testLabel") { status ->
                    Text(
                        text = when (status) {
                            VaultTestStatus.Idle -> stringResource(R.string.vault_test)
                            VaultTestStatus.Testing -> stringResource(R.string.vault_testing)
                            is VaultTestStatus.Ok -> stringResource(R.string.vault_test_ok, status.latencyMs)
                            is VaultTestStatus.HttpError -> stringResource(R.string.vault_test_http_err, status.code)
                            is VaultTestStatus.Error -> stringResource(R.string.vault_test_err)
                        },
                        style = AgentTypography.caption,
                        color = when (status) {
                            is VaultTestStatus.Ok -> Tokens.statusAlive
                            is VaultTestStatus.HttpError, is VaultTestStatus.Error -> Tokens.statusDead
                            VaultTestStatus.Testing -> Tokens.textTertiary
                            VaultTestStatus.Idle -> Tokens.accent
                        }
                    )
                }
            }
        }
    }
}

private fun copySensitiveKey(context: Context, key: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText("api_key", key)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
    }
    cm.setPrimaryClip(clip)
}

private fun clearClipboardIfMatching(context: Context, expected: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val current = cm.primaryClip?.getItemAt(0)?.text?.toString()
    if (current == expected) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            cm.clearPrimaryClip()
        } else {
            cm.setPrimaryClip(ClipData.newPlainText("", ""))
        }
    }
}
