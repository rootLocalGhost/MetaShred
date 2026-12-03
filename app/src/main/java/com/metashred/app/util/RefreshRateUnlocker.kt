package com.metashred.app.util

import android.os.Build
import android.util.Log
import android.view.Window
import android.view.WindowManager

/**
 * Utility responsible for bypassing vendor-level display refresh rate locks
 * (such as Infinix / Transsion XOS / HiOS, MIUI, ColorOS 90Hz caps) and forcing
 * the maximum hardware supported display refresh rate (120Hz / 144Hz) for MetaShred.
 */
object RefreshRateUnlocker {
    private const val TAG = "RefreshRateUnlocker"

    /**
     * Scans all supported display modes and configures window parameters to unlock
     * maximum refresh rate supported by the device.
     */
    fun unlockHighRefreshRate(window: Window) {
        runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.context.display
            } else {
                @Suppress("DEPRECATION")
                window.windowManager.defaultDisplay
            } ?: return@runCatching

            val supportedModes = display.supportedModes ?: return@runCatching
            if (supportedModes.isEmpty()) return@runCatching

            val maxMode = supportedModes.maxByOrNull { it.refreshRate } ?: return@runCatching
            val maxRefreshRate = maxMode.refreshRate

            Log.d(TAG, "Unlocking 120Hz+ refresh rate: Target=${maxRefreshRate}Hz (Mode ID=${maxMode.modeId})")

            val layoutParams = window.attributes
            layoutParams.preferredDisplayModeId = maxMode.modeId

            try {
                val fieldMax = WindowManager.LayoutParams::class.java.getField("preferredMaxRefreshRate")
                val fieldMin = WindowManager.LayoutParams::class.java.getField("preferredMinRefreshRate")
                fieldMax.setFloat(layoutParams, maxRefreshRate)
                fieldMin.setFloat(layoutParams, maxRefreshRate)
            } catch (e: Exception) {
                Log.w(TAG, "Reflection for preferred refresh rate fallback skipped", e)
            }

            window.attributes = layoutParams
        }.onFailure { e ->
            Log.e(TAG, "Failed to set high refresh rate window attributes", e)
        }
    }
}
