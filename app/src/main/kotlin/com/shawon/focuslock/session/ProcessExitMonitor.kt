package com.shawon.focuslock.session

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.domain.model.AppLanguage

data class ProcessExitReport(
    val timestampMs: Long,
    val label: String,
    val isUserInitiated: Boolean,
)

/**
 * Inspects Android 11+ (API 30+) historical process exit reasons so FocusLock
 * can honestly explain why an active session was interrupted (e.g., stopped
 * from the Android 13+ "Active apps" drawer or Force Stop in Settings).
 */
object ProcessExitMonitor {

    fun findLatestExitSince(context: Context, sinceWallMs: Long, language: AppLanguage = AppLanguage.SYSTEM): ProcessExitReport? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return null
            val reasons = am.getHistoricalProcessExitReasons(context.packageName, 0, 5)
            val match = reasons
                .filter { it.timestamp >= sinceWallMs }
                .maxByOrNull { it.timestamp }
                ?: return null
            mapExitInfo(context, match, language)
        } catch (_: Exception) {
            null
        }
    }

    private fun mapExitInfo(context: Context, info: ApplicationExitInfo, language: AppLanguage): ProcessExitReport {
        val ss = AppStringsProvider.get(context, language).session
        val reason = info.reason
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            reason == ApplicationExitInfo.REASON_USER_STOPPED
        ) {
            return ProcessExitReport(
                timestampMs = info.timestamp,
                label = ss.exitUserStopped,
                isUserInitiated = true,
            )
        }
        return when (reason) {
            ApplicationExitInfo.REASON_USER_REQUESTED -> ProcessExitReport(
                timestampMs = info.timestamp,
                label = ss.exitUserRequested,
                isUserInitiated = true,
            )
            ApplicationExitInfo.REASON_PERMISSION_CHANGE -> ProcessExitReport(
                timestampMs = info.timestamp,
                label = ss.exitPermChange,
                isUserInitiated = true,
            )
            ApplicationExitInfo.REASON_LOW_MEMORY,
            ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,
            -> ProcessExitReport(
                timestampMs = info.timestamp,
                label = ss.exitLowMem,
                isUserInitiated = false,
            )
            ApplicationExitInfo.REASON_CRASH,
            ApplicationExitInfo.REASON_CRASH_NATIVE,
            ApplicationExitInfo.REASON_ANR,
            -> ProcessExitReport(
                timestampMs = info.timestamp,
                label = ss.exitCrash,
                isUserInitiated = false,
            )
            else -> ProcessExitReport(
                timestampMs = info.timestamp,
                label = ss.exitInterrupted,
                isUserInitiated = false,
            )
        }
    }
}
