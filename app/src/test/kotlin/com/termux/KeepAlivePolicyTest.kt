package com.termux

import android.app.PendingIntent
import android.net.wifi.WifiManager
import android.os.Build
import com.termux.state.KeepAlivePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeepAlivePolicyTest {

    @Test
    fun holdsLocksOnlyWhenEnabledAndSessionsOrTasksExist() {
        assertTrue(KeepAlivePolicy.shouldHoldLocks(keepAliveEnabled = true, activeSessionCount = 1, activeTaskCount = 0))
        assertTrue(KeepAlivePolicy.shouldHoldLocks(keepAliveEnabled = true, activeSessionCount = 0, activeTaskCount = 1))
        assertFalse(KeepAlivePolicy.shouldHoldLocks(keepAliveEnabled = true, activeSessionCount = 0, activeTaskCount = 0))
        assertFalse(KeepAlivePolicy.shouldHoldLocks(keepAliveEnabled = false, activeSessionCount = 2, activeTaskCount = 1))
    }

    @Test
    fun batteryBannerShowsOnlyWhenKeepAliveNeedsExemptionAndNotDismissed() {
        assertTrue(
            KeepAlivePolicy.shouldShowBatteryBanner(
                keepAliveEnabled = true,
                activeSessionCount = 1,
                batteryUnrestricted = false,
                dismissedThisRun = false
            )
        )
        assertFalse(
            KeepAlivePolicy.shouldShowBatteryBanner(
                keepAliveEnabled = true,
                activeSessionCount = 0,
                batteryUnrestricted = false,
                dismissedThisRun = false
            )
        )
        assertFalse(
            KeepAlivePolicy.shouldShowBatteryBanner(
                keepAliveEnabled = true,
                activeSessionCount = 1,
                batteryUnrestricted = true,
                dismissedThisRun = false
            )
        )
        assertFalse(
            KeepAlivePolicy.shouldShowBatteryBanner(
                keepAliveEnabled = true,
                activeSessionCount = 1,
                batteryUnrestricted = false,
                dismissedThisRun = true
            )
        )
        assertFalse(
            KeepAlivePolicy.shouldShowBatteryBanner(
                keepAliveEnabled = false,
                activeSessionCount = 1,
                batteryUnrestricted = false,
                dismissedThisRun = false
            )
        )
    }

    @Test
    @Suppress("DEPRECATION")
    fun selectsLowLatencyWifiLockFromAndroid10AndHighPerfBefore() {
        assertEquals(WifiManager.WIFI_MODE_FULL_HIGH_PERF, KeepAlivePolicy.recommendedWifiLockMode(Build.VERSION_CODES.P))
        assertEquals(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, KeepAlivePolicy.recommendedWifiLockMode(Build.VERSION_CODES.Q))
        assertEquals(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, KeepAlivePolicy.recommendedWifiLockMode(35))
    }

    @Test
    fun pendingIntentFlagsAlwaysIncludeUpdateCurrentAndImmutable() {
        val flags = KeepAlivePolicy.pendingIntentFlags()
        assertTrue((flags and PendingIntent.FLAG_UPDATE_CURRENT) != 0)
        assertTrue((flags and PendingIntent.FLAG_IMMUTABLE) != 0)
    }
}
