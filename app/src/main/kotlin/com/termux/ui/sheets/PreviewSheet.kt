package com.termux.ui.sheets

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.termux.R
import com.termux.state.AttachKind
import com.termux.state.AttachmentUi
import com.termux.ui.attach.AttachmentCopier
import com.termux.ui.theme.AgentTypography
import com.termux.ui.theme.LocalGlassTheme
import com.termux.ui.theme.Tokens
import com.termux.ui.theme.cardRadius
import com.termux.ui.theme.glassThinSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_PREVIEW_LINES = 40
private const val MAX_IMAGE_DIM = 1440

@Composable
fun PreviewSheet(
    attachment: AttachmentUi.Ready,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassTheme.current
    val density = LocalDensity.current
    val stroke = Tokens.hairlineWidth(density)
    val cardShape = RoundedCornerShape(glass.cardRadius())
    val clipboard = LocalClipboardManager.current

    SheetScaffold(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Tokens.space12)
        ) {
            Text(
                text = attachment.displayName,
                style = AgentTypography.title,
                color = Tokens.textPrimary
            )
            Text(
                text = AttachmentCopier.formatBytes(attachment.bytes),
                style = AgentTypography.caption,
                color = Tokens.textTertiary
            )

            if (attachment.kind == AttachKind.Image) {
                val bitmapState = produceState<ImageBitmap?>(initialValue = null, attachment.path) {
                    value = withContext(Dispatchers.IO) { decodePreviewBitmap(attachment.path) }
                }
                val bmp = bitmapState.value
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = attachment.displayName,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .clip(cardShape)
                            .border(
                                width = if (glass.isGlass) 1.dp else stroke,
                                color = if (glass.isGlass) Tokens.glassThinRim else Tokens.hairline,
                                shape = cardShape
                            )
                    )
                }
            } else {
                val textPreview = produceState<String?>(initialValue = null, attachment.path) {
                    value = withContext(Dispatchers.IO) { readTextPreview(attachment.path) }
                }.value

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassThinSurface(glass = glass, shape = cardShape, solidStroke = stroke)
                        .padding(Tokens.space12)
                ) {
                    Text(
                        text = textPreview ?: stringResource(R.string.preview_binary_hint),
                        style = AgentTypography.monoSmall,
                        color = Tokens.textSecondary
                    )
                }
            }

            Text(
                text = attachment.path,
                style = AgentTypography.monoMicro,
                color = Tokens.textTertiary
            )

            SheetPrimaryButton(
                text = stringResource(R.string.preview_copy_path),
                onClick = {
                    clipboard.setText(AnnotatedString(attachment.path))
                    requestDismiss()
                }
            )
        }
    }
}

private fun decodePreviewBitmap(path: String): ImageBitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > MAX_IMAGE_DIM) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

private fun readTextPreview(path: String): String? {
    return try {
        val file = File(path)
        if (!file.exists()) return null
        val header = file.inputStream().use { stream ->
            val buf = ByteArray(512)
            val count = stream.read(buf)
            if (count <= 0) ByteArray(0) else buf.copyOf(count)
        }
        if (header.any { it == 0.toByte() }) return null
        val lines = file.bufferedReader().useLines { seq -> seq.take(MAX_PREVIEW_LINES).toList() }
        if (lines.isEmpty()) "" else lines.joinToString("\n")
    } catch (_: Throwable) {
        null
    }
}
