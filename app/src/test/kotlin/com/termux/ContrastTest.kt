package com.termux

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.termux.ui.theme.Tokens
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow

class ContrastTest {
    @Test
    fun textSecondaryMaintainsWcagAaOverBrightestBackdropAndGlassFills() {
        val peakBackdrop = brightestBackdropPixel()
        val regularOnPeak = Tokens.glassRegularFill.compositeOver(peakBackdrop)
        val thinOnRegularOnPeak = Tokens.glassThinFill.compositeOver(regularOnPeak)
        val thinOnPeak = Tokens.glassThinFill.compositeOver(peakBackdrop)
        val thickBlurOnPeak = Tokens.glassThickFillBlur.compositeOver(peakBackdrop)
        val thickFallbackOnPeak = Tokens.glassThickFillFallback.compositeOver(peakBackdrop)
        val viewportOnPeak = Tokens.glassViewport.compositeOver(peakBackdrop)

        val surfaces = mapOf(
            "glassRegular" to regularOnPeak,
            "glassThinOverRegular" to thinOnRegularOnPeak,
            "glassThinOverPeakBackdrop" to thinOnPeak,
            "glassThickBlur" to thickBlurOnPeak,
            "glassThickFallback" to thickFallbackOnPeak,
            "glassViewport" to viewportOnPeak
        )

        surfaces.forEach { (name, bg) ->
            val ratio = contrastRatio(Tokens.textSecondary, bg)
            assertTrue(
                "$name contrast ratio ($ratio) must be >= 4.5 for textSecondary",
                ratio >= 4.5
            )
        }
    }

    private fun brightestBackdropPixel(): Color {
        val width = 108f
        val height = 240f
        val maxDim = max(width, height)
        var brightest = Tokens.backdropBase
        var bestLum = relativeLuminance(brightest)

        for (yi in 0..240) {
            for (xi in 0..108) {
                var c = Tokens.backdropBase
                c = sampleBlob(c, xi.toFloat(), yi.toFloat(), 0.20f * width, 0.12f * height, 0.55f * maxDim, Tokens.backdropBlobBlue)
                c = sampleBlob(c, xi.toFloat(), yi.toFloat(), 0.85f * width, 0.35f * height, 0.45f * maxDim, Tokens.backdropBlobCyan)
                c = sampleBlob(c, xi.toFloat(), yi.toFloat(), 0.30f * width, 0.85f * height, 0.60f * maxDim, Tokens.backdropBlobViolet)
                val lum = relativeLuminance(c)
                if (lum > bestLum) {
                    bestLum = lum
                    brightest = c
                }
            }
        }
        return brightest
    }

    private fun sampleBlob(
        dst: Color,
        x: Float,
        y: Float,
        cx: Float,
        cy: Float,
        radius: Float,
        blob: Color
    ): Color {
        val dist = hypot(x - cx, y - cy)
        if (dist >= radius) return dst
        val falloff = 1f - (dist / radius)
        return blob.copy(alpha = blob.alpha * falloff).compositeOver(dst)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg.compositeOver(bg))
        val l2 = relativeLuminance(bg)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.04045) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
