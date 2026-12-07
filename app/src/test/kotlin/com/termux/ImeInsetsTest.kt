package com.termux

import com.termux.ui.terminal.ImeInsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeInsetsTest {
    @Test
    fun viewportResizesWithoutNegativeOrClippedBottomWhenImeOpens() {
        val totalScreenPx = 2400
        val topChromePx = 192
        val bottomChromePx = 144
        val navBarPx = 48
        val imeBottomPx = 820

        val closedHeight = ImeInsets.computeTerminalViewportHeightPx(
            totalHeightPx = totalScreenPx,
            topChromePx = topChromePx,
            bottomChromePx = bottomChromePx,
            imeBottomPx = 0,
            navBarBottomPx = navBarPx
        )
        val openHeight = ImeInsets.computeTerminalViewportHeightPx(
            totalHeightPx = totalScreenPx,
            topChromePx = topChromePx,
            bottomChromePx = bottomChromePx,
            imeBottomPx = imeBottomPx,
            navBarBottomPx = navBarPx
        )

        assertTrue(closedHeight >= (totalScreenPx * 0.80f).toInt())
        assertEquals(totalScreenPx - topChromePx - bottomChromePx - imeBottomPx, openHeight)
        assertTrue(openHeight > 0)
    }
}
