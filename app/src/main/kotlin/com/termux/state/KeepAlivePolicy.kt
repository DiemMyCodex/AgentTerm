package com.termux.state

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import com.termux.shared.android.PermissionUtils

object KeepAlivePolicy {

    @JvmStatic
    fun shouldHoldLocks(keepAliveEnabled: Boolean, activeSessionCount: Int, activeTaskCount: Int): Boolean =
        keepAliveEnabled && (activeSessionCount > 0 || activeTaskCount > 0)

    @JvmStatic
    fun shouldShowBatteryBanner(
        keepAliveEnabled: Boolean,
        activeSessionCount: Int,
        batteryUnrestricted: Boolean,
        dismissedThisRun: Boolean
    ): Boolean = keepAliveEnabled && activeSessionCount > 0 && !batteryUnrestricted && !dismissedThisRun

    @JvmStatic
    @SuppressLint("NewApi")
    @Suppress("DEPRECATION")
    fun recommendedWifiLockMode(sdkInt: Int): Int =
        if (sdkInt >= Build.VERSION_CODES.Q) WifiManager.WIFI_MODE_FULL_LOW_LATENCY
        else WifiManager.WIFI_MODE_FULL_HIGH_PERF

    @JvmStatic
    fun pendingIntentFlags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun isIgnoringBatteryOptimizations(context: Context): Boolean =
        PermissionUtils.checkIfBatteryOptimizationsDisabled(context)

    fun requestUnrestrictedBattery(context: Context) {
        val error = PermissionUtils.requestDisableBatteryOptimizations(context)
        if (error != null) openAppInfoSettings(context)
    }

    fun openAppInfoSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
