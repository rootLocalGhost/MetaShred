package com.rootlocalghost.metashred.util

import android.content.Context
import android.os.Build
import android.util.Log
import android.view.Window
import android.view.WindowManager

/**
 * Selects the highest refresh rate display mode that matches the current resolution.
 * Helps prevent vendor-level 60 Hz or 90 Hz caps on 120 Hz and 144 Hz panels.
 */
object RefreshRateUnlocker {
    private const val TAG = "RefreshRateUnlocker"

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

            val currentMode = display.mode
            val sameResolutionModes = supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            val candidateModes = sameResolutionModes.ifEmpty { supportedModes.toList() }
            val maxMode = candidateModes.maxByOrNull { it.refreshRate } ?: return
            val params = window.attributes

            var updated = false
            if (params.preferredDisplayModeId != maxMode.modeId) {
                params.preferredDisplayModeId = maxMode.modeId
                updated = true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                params.preferredRefreshRate != maxMode.refreshRate
            ) {
                params.preferredRefreshRate = maxMode.refreshRate
                updated = true
            }

            if (updated) {
                window.attributes = params
                Log.d(
                    TAG,
                    "Selected ${maxMode.refreshRate} Hz mode (${maxMode.physicalWidth}x${maxMode.physicalHeight}, id=${maxMode.modeId})"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update display refresh rate", e)
        }
    }
}
