package com.termux.ui.terminal

import android.app.Activity
import android.view.View
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Edge-to-edge and IME inset helpers using WindowCompat/ViewCompat so behavior
 * remains consistent under targetSdk = 28.
 */
object ImeInsets {
    fun configureWindow(activity: Activity) {
        val window = activity.window
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
    }

    fun observeImeVisibility(view: View, onImeChanged: (Boolean) -> Unit) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            onImeChanged(imeVisible)
            ViewCompat.onApplyWindowInsets(v, insets)
        }
    }

    /**
     * Compute remaining visible terminal height when top/bottom chrome and IME occupy space.
     * Used both at runtime and in unit tests to guarantee the bottom row is never clipped.
     */
    fun computeTerminalViewportHeightPx(
        totalHeightPx: Int,
        topChromePx: Int,
        bottomChromePx: Int,
        imeBottomPx: Int,
        navBarBottomPx: Int
    ): Int {
        val effectiveBottomInset = maxOf(imeBottomPx, navBarBottomPx)
        return (totalHeightPx - topChromePx - bottomChromePx - effectiveBottomInset).coerceAtLeast(0)
    }
}

@Composable
fun Modifier.agentBottomInsets(): Modifier =
    this.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
