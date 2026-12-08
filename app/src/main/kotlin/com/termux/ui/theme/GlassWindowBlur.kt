package com.termux.ui.theme

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.PowerManager
import android.util.TypedValue
import android.view.Window
import android.view.WindowManager
import androidx.core.view.WindowCompat

/**
 * Sole allowlisted file for Android 12+ real window blur on Sheet Dialog windows.
 * Compose UI stays free of blur modifiers and uses static backdrop rendering instead.
 */
object GlassWindowBlur {
    private const val SHEET_BLUR_RADIUS_DP = 28f
    private const val SHEET_DIM_BLUR_ACTIVE = 0.14f
    private const val SHEET_DIM_FALLBACK = 0.44f

    fun isSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm?.isPowerSaveMode == true) return false
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return false
        return wm.isCrossWindowBlurEnabled
    }

    fun applyDialogBlur(window: Window?, context: Context, enabled: Boolean, secureWindow: Boolean): Boolean {
        window ?: return false
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        if (secureWindow) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !enabled || !isSupported(context)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                window.setBackgroundBlurRadius(0)
                window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply { blurBehindRadius = 0 }
            }
            window.setDimAmount(SHEET_DIM_FALLBACK)
            return false
        }

        val radiusPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            SHEET_BLUR_RADIUS_DP,
            context.resources.displayMetrics
        ).toInt().coerceAtLeast(1)

        window.setDimAmount(SHEET_DIM_BLUR_ACTIVE)
        window.setBackgroundBlurRadius(radiusPx)
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.apply { blurBehindRadius = radiusPx }
        return true
    }
}
