package com.shawon.focuslock.session

import android.content.Context
import android.content.Intent
import android.os.Build
import com.shawon.focuslock.services.FocusForegroundService

class SessionServiceBridge(private val context: Context) {

    fun syncForActiveSession(
        remainingMillis: Long,
        stealthModeNoFgs: Boolean,
        accessibilityLive: Boolean,
    ): String? {
        if (stealthModeNoFgs && accessibilityLive) {
            stop()
            return null
        }
        return start(remainingMillis)
    }

    fun start(remainingMillis: Long): String? {
        return try {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = FocusForegroundService.ACTION_START
                putExtra(FocusForegroundService.EXTRA_REMAINING_MS, remainingMillis)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            null
        } catch (e: Exception) {
            "Background service could not start (${e.javaClass.simpleName}). Timer is still running."
        }
    }

    fun updateNotification(remainingMillis: Long) {
        if (!FocusForegroundService.isRunning.value) return
        try {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = FocusForegroundService.ACTION_UPDATE
                putExtra(FocusForegroundService.EXTRA_REMAINING_MS, remainingMillis)
            }
            context.startService(intent)
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    fun stop() {
        if (FocusForegroundService.isRunning.value) {
            try {
                context.startService(
                    Intent(context, FocusForegroundService::class.java).apply {
                        action = FocusForegroundService.ACTION_STOP
                    },
                )
            } catch (_: Exception) {
                // Safe ignore if background start is restricted
            }
        }
        try {
            context.stopService(Intent(context, FocusForegroundService::class.java))
        } catch (_: Exception) {
            // Already stopped
        }
    }
}
