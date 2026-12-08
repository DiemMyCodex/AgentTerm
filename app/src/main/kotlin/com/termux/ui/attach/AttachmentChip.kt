package com.termux.ui.attach

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.AttachKind
import com.termux.state.AttachmentUi
import com.termux.ui.icons.Lucide
import com.termux.ui.sheets.isAnimatorEnabled
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.chipRadius
import com.termux.ui.theme.chromeFill
import com.termux.ui.theme.thinFill
import com.termux.ui.theme.topHighlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AttachmentChipRow(
    attachments: List<AttachmentUi>,
    onChipClick: (AttachmentUi) -> Unit,
    onRetry: (AttachmentUi.Failed) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTheme.current
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .height(Tokens.attachmentRowHeight)
            .background(glass.chromeFill()),
        contentPadding = PaddingValues(horizontal = Tokens.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(Tokens.space8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(attachments, key = { it.id }) { item ->
            AttachmentChip(
                item = item,
                onClick = {
                    if (item is AttachmentUi.Failed) onRetry(item) else onChipClick(item)
                },
                onRemove = { onRemove(item.id) }
            )
        }
    }
}

@Composable
private fun AttachmentChip(
    item: AttachmentUi,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalGlassTheme.current
    val stroke = Tokens.hairlineWidth(LocalDensity.current)
    val animate = remember(context) { isAnimatorEnabled(context) }
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    var removing by remember { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        if (animate) {
            progress.animateTo(1f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }

    val shape = RoundedCornerShape(glass.chipRadius())
    val borderColor = when {
        item is AttachmentUi.Failed -> Tokens.statusDeadBorder
        glass.isGlass -> Tokens.glassThinRim
        else -> Tokens.hairline
    }
    val borderWidth = if (glass.isGlass) 1.dp else stroke
    val removeDesc = stringResource(R.string.cd_remove_attachment)

    Column(
        modifier = Modifier
            .height(Tokens.chipHeight)
            .graphicsLayer {
                alpha = progress.value
                val scale = 0.96f + 0.04f * progress.value
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(glass.thinFill())
            .border(width = borderWidth, color = borderColor, shape = shape)
            .let { if (glass.isGlass) it.topHighlight(Tokens.glassThinHighlight) else it }
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(start = Tokens.space8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChipLeadingIcon(item = item)
            Spacer(modifier = Modifier.width(Tokens.space8))
            Text(
                text = item.displayName,
                style = AgentTypography.monoSmall,
                color = Tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
                modifier = Modifier.widthIn(max = 120.dp)
            )
            Spacer(modifier = Modifier.width(Tokens.space8))
            ChipTrailingBadge(item = item)
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = Tokens.actionKeyMin, minHeight = Tokens.chipHeight)
                    .semantics { contentDescription = removeDesc }
                    .clickable(
                        enabled = !removing,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            removing = true
                            if (!animate) {
                                onRemove()
                            } else {
                                scope.launch {
                                    progress.animateTo(
                                        0f,
                                        tween(durationMillis = 120, easing = FastOutSlowInEasing)
                                    )
                                    onRemove()
                                }
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = null,
                    tint = Tokens.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        if (item is AttachmentUi.Copying) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Tokens.pressed)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(item.progress.coerceIn(0.05f, 1f))
                        .height(2.dp)
                        .background(Tokens.accent)
                )
            }
        }
    }
}

@Composable
private fun ChipLeadingIcon(item: AttachmentUi) {
    if (item is AttachmentUi.Ready && item.kind == AttachKind.Image) {
        val thumb = rememberImageThumbnail(path = item.path, targetPx = 40)
        if (thumb != null) {
            Image(
                bitmap = thumb,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            return
        }
    }
    Icon(
        imageVector = Lucide.FileText,
        contentDescription = null,
        tint = Tokens.textSecondary,
        modifier = Modifier.size(16.dp)
    )
}

@Composable
private fun ChipTrailingBadge(item: AttachmentUi) {
    when (item) {
        is AttachmentUi.Ready -> {
            Text(
                text = AttachmentCopier.formatBytes(item.bytes),
                style = AgentTypography.caption,
                color = Tokens.textTertiary
            )
            Spacer(modifier = Modifier.width(Tokens.space4))
            Icon(
                imageVector = Lucide.Check,
                contentDescription = null,
                tint = Tokens.statusAlive,
                modifier = Modifier.size(14.dp)
            )
        }
        is AttachmentUi.Failed -> {
            Text(
                text = item.reason,
                style = AgentTypography.caption,
                color = Tokens.statusDead,
                maxLines = 1
            )
        }
        is AttachmentUi.Copying -> Unit
    }
}

@Composable
private fun rememberImageThumbnail(path: String, targetPx: Int): ImageBitmap? {
    val state = produceState<ImageBitmap?>(initialValue = null, path, targetPx) {
        value = withContext(Dispatchers.IO) {
            decodeThumbnail(path, targetPx)?.asImageBitmap()
        }
    }
    return state.value
}

private fun decodeThumbnail(path: String, targetPx: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > targetPx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, opts)
    } catch (_: Throwable) {
        null
    }
}
