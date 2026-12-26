package com.shawon.focuslock.blocking

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.shawon.focuslock.core.permissions.PermissionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class UsageStatsFallbackDetector(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onForegroundPackage: (String?) -> Unit,
) {
    private var job: Job? = null
    private var lastEventTimeMs: Long = 0L
    private var lastDetectedPackage: String? = null
    private var initialStatsChecked: Boolean = false

    fun isRunning(): Boolean = job?.isActive == true

    fun start() {
        if (job?.isActive == true) return
        lastEventTimeMs = System.currentTimeMillis() - INITIAL_LOOKBACK_MS
        job = scope.launch(Dispatchers.Default) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            while (isActive) {
                val interactive = powerManager?.isInteractive ?: true
                if (interactive && PermissionManager.isUsageAccessGranted(context)) {
                    val detected = queryLatestForegroundPackage()
                    if (detected != null) {
                        lastDetectedPackage = detected
                        onForegroundPackage(detected)
                    } else if (lastDetectedPackage == null) {
                        onForegroundPackage(null)
                    }
                    delay(POLL_ACTIVE_MS)
                } else {
                    delay(POLL_IDLE_SCREEN_OFF_MS)
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        lastDetectedPackage = null
        initialStatsChecked = false
    }

    private fun queryLatestForegroundPackage(): String? {
        return try {
            val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return null
            val now = System.currentTimeMillis()
            val lookback = if (lastDetectedPackage == null) (now - MAX_LOOKBACK_MS) else (lastEventTimeMs - 1_000L)
            val begin = lookback.coerceAtLeast(now - MAX_LOOKBACK_MS)
            val events = manager.queryEvents(begin, now) ?: return null

            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestTs = begin
            val targetType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                UsageEvents.Event.MOVE_TO_FOREGROUND
            }

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == targetType &&
                    event.timeStamp >= latestTs &&
                    event.timeStamp <= now + FUTURE_SKEW_TOLERANCE_MS &&
                    !event.packageName.isNullOrBlank()
                ) {
                    latestTs = event.timeStamp
                    latestPkg = event.packageName
                }
            }
            if (latestPkg != null) {
                lastEventTimeMs = latestTs
                return latestPkg
            }
            if (!initialStatsChecked && lastDetectedPackage == null) {
                initialStatsChecked = true
                val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 120_000L, now)
                val recent = stats?.filter { it.lastTimeUsed in (now - 120_000L)..(now + FUTURE_SKEW_TOLERANCE_MS) }
                    ?.maxByOrNull { it.lastTimeUsed }
                if (recent != null && !recent.packageName.isNullOrBlank()) {
                    lastEventTimeMs = recent.lastTimeUsed
                    return recent.packageName
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val POLL_ACTIVE_MS = 1_000L
        private const val POLL_IDLE_SCREEN_OFF_MS = 12_000L
        private const val INITIAL_LOOKBACK_MS = 15_000L
        private const val MAX_LOOKBACK_MS = 10 * 60 * 1000L
        private const val FUTURE_SKEW_TOLERANCE_MS = 5_000L
    }
}
