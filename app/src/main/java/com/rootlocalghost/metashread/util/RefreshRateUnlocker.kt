package com.rootlocalghost.metashread.util

import android.content.Context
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
        try {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.context.display
            } else {
                @Suppress("DEPRECATION")
                val windowManager = window.context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                @Suppress("DEPRECATION")
                windowManager?.defaultDisplay
            } ?: return

            val supportedModes = display.supportedModes
            if (supportedModes.isEmpty()) return

            val maxMode = supportedModes.maxByOrNull { it.refreshRate } ?: return
            val params = window.attributes

            var updated = false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (params.preferredDisplayModeId != maxMode.modeId) {
                    params.preferredDisplayModeId = maxMode.modeId
                    updated = true
                }
            }

            if (updated) {
                window.attributes = params
                Log.d(TAG, "Unlocked high refresh rate: ${maxMode.refreshRate}Hz (modeId=${maxMode.modeId})")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unlock high refresh rate", e)
        }
    }
}
