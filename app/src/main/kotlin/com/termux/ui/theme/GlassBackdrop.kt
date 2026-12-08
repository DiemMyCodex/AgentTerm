package com.termux.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Generates and caches a 1/4-resolution static ambient backdrop bitmap on Dispatchers.Default.
 */
object GlassBackdropRenderer {
    @Volatile
    private var cachedKey: Pair<Int, Int>? = null

    @Volatile
    private var cachedBitmap: ImageBitmap? = null

    fun getOrRender(fullWidthPx: Int, fullHeightPx: Int): ImageBitmap {
        val w = (fullWidthPx / 4).coerceIn(64, 640)
        val h = (fullHeightPx / 4).coerceIn(64, 1024)
        val key = w to h
        cachedBitmap?.let { if (cachedKey == key) return it }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Tokens.backdropBase.toArgb())

        val ref = max(w, h).toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        drawBlob(canvas, paint, w * 0.20f, h * 0.12f, ref * 0.55f, Tokens.backdropBlobBlue.toArgb())
        drawBlob(canvas, paint, w * 0.85f, h * 0.35f, ref * 0.45f, Tokens.backdropBlobCyan.toArgb())
        drawBlob(canvas, paint, w * 0.30f, h * 0.85f, ref * 0.60f, Tokens.backdropBlobViolet.toArgb())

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
}

@Composable
fun GlassBackdropLayer(
    glassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!glassEnabled) {
        androidx.compose.foundation.layout.Box(
            modifier = modifier
                .fillMaxSize()
                .background(Tokens.canvas)
        )
        return
    }

    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Tokens.backdropBase)
    ) {
        val widthPx = with(density) { maxWidth.toPx().toInt().coerceAtLeast(1) }
        val heightPx = with(density) { maxHeight.toPx().toInt().coerceAtLeast(1) }
        val image = produceState<ImageBitmap?>(initialValue = null, widthPx, heightPx) {
            value = withContext(Dispatchers.Default) {
                GlassBackdropRenderer.getOrRender(widthPx, heightPx)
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
