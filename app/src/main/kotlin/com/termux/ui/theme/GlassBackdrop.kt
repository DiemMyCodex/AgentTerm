package com.termux.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import com.termux.state.AccentPreset
import com.termux.state.TerminalScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Generates and caches a 1/4-resolution static ambient backdrop bitmap on Dispatchers.Default.
 */
object GlassBackdropRenderer {
    private data class CacheKey(val w: Int, val h: Int, val accent: AccentPreset, val scheme: TerminalScheme)

    @Volatile
    private var cachedKey: CacheKey? = null

    @Volatile
    private var cachedBitmap: ImageBitmap? = null

    fun getOrRender(
        fullWidthPx: Int,
        fullHeightPx: Int,
        accent: AccentPreset = AccentPreset.Cobalt,
        scheme: TerminalScheme = TerminalScheme.Obsidian
    ): ImageBitmap {
        val w = (fullWidthPx / 4).coerceIn(64, 640)
        val h = (fullHeightPx / 4).coerceIn(64, 1024)
        val key = CacheKey(w, h, accent, scheme)
        cachedBitmap?.let { if (cachedKey == key) return it }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val base = if (scheme == TerminalScheme.Obsidian) Tokens.backdropBase else Tokens.terminalPalette(scheme).background
        canvas.drawColor(base.toArgb())

        val ref = max(w, h).toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        val primaryBlob = Tokens.backdropPrimaryBlob(accent).toArgb()
        drawBlob(canvas, paint, w * 0.20f, h * 0.12f, ref * 0.55f, primaryBlob)
        drawBlob(canvas, paint, w * 0.85f, h * 0.35f, ref * 0.45f, Tokens.backdropBlobCyan.toArgb())
        drawBlob(canvas, paint, w * 0.30f, h * 0.85f, ref * 0.60f, Tokens.backdropBlobViolet.toArgb())
        applyFrostedMicroGrain(bmp)

        val image = bmp.asImageBitmap()
        cachedKey = key
        cachedBitmap = image
        return image
    }

    private fun drawBlob(
        canvas: Canvas,
        paint: Paint,
        cx: Float,
        cy: Float,
        radius: Float,
        argb: Int
    ) {
        val transparent = argb and 0x00FFFFFF
        paint.shader = RadialGradient(
            cx,
            cy,
            radius.coerceAtLeast(1f),
            intArrayOf(argb, transparent),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun applyFrostedMicroGrain(bmp: Bitmap) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        var seed = 0x51F3A92D
        for (i in pixels.indices) {
            seed = seed * 1664525 + 1013904223
            val delta = ((seed ushr 29) and 3) - 1
            if (delta == 0) continue
            val c = pixels[i]
            val r = ((c shr 16) and 0xFF) + delta
            val g = ((c shr 8) and 0xFF) + delta
            val b = (c and 0xFF) + delta
            pixels[i] = (0xFF shl 24) or
                (r.coerceIn(0, 255) shl 16) or
                (g.coerceIn(0, 255) shl 8) or
                b.coerceIn(0, 255)
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}

@Composable
fun GlassBackdropLayer(
    glassEnabled: Boolean,
    accentPreset: AccentPreset = AccentPreset.Cobalt,
    terminalScheme: TerminalScheme = TerminalScheme.Obsidian,
    modifier: Modifier = Modifier
) {
    val baseBg = Tokens.terminalPalette(terminalScheme).background
    if (!glassEnabled) {
        Box(modifier = modifier.fillMaxSize().background(baseBg))
        return
    }

    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxSize().background(baseBg)) {
        val widthPx = with(density) { maxWidth.toPx().toInt().coerceAtLeast(1) }
        val heightPx = with(density) { maxHeight.toPx().toInt().coerceAtLeast(1) }
        val image = produceState<ImageBitmap?>(
            initialValue = null,
            widthPx,
            heightPx,
            accentPreset,
            terminalScheme
        ) {
            value = withContext(Dispatchers.Default) {
                GlassBackdropRenderer.getOrRender(widthPx, heightPx, accentPreset, terminalScheme)
            }
        }.value

        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
