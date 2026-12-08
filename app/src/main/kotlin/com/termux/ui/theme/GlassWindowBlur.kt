package com.termux.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.util.TypedValue
import android.view.WindowManager

/**
 * Sole allowlisted file for Android 12+ window background blur on Sheets.
 * Compose views stay blur-free via static backdrop rendering instead.
 */
object GlassWindowBlur {
    private const val SHEET_BLUR_RADIUS_DP = 28f

    fun isSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm?.isPowerSaveMode == true) return false
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return false
        return wm.isCrossWindowBlurEnabled
    }

    fun applySheetBlur(activity: Activity?, enabled: Boolean): Boolean {
        val window = activity?.window ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        if (!enabled || !isSupported(activity)) {
            window.setBackgroundBlurRadius(0)
            window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            return false
        }
        val radiusPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            SHEET_BLUR_RADIUS_DP,
            activity.resources.displayMetrics
        ).toInt().coerceAtLeast(1)
        window.setBackgroundBlurRadius(radiusPx)
        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.apply { blurBehindRadius = radiusPx }
        return true
    }
}
