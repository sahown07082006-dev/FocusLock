package com.shawon.focuslock.session

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.shawon.focuslock.MainActivity
import com.shawon.focuslock.R
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.scheduler.alarms.SessionWatchdogReceiver

/**
 * Battery-conscious alarm coordinator:
 * 1) Single exact RTC_WAKEUP alarm at plannedEndWallMs for accurate session completion.
 * 2) Low-overhead non-wakeup RTC periodic check (every 10 min) so long 12h sessions
 *    do not continuously wake the CPU from Doze.
 */
object SessionWatchdog {

    private const val REQUEST_CODE_CHECK = 5201
    private const val REQUEST_CODE_EXACT_END = 5202
    private const val CHECK_INTERVAL_MS = 10 * 60_000L
    private const val CHANNEL_ID = "focuslock_watchdog_channel"
    private const val NOTIFICATION_ID_WARNING = 4201
    private const val NOTIFICATION_ID_COMPLETE = 4202

    fun scheduleSessionAlarms(context: Context, plannedEndWallMs: Long) {
        val remaining = (plannedEndWallMs - System.currentTimeMillis()).coerceAtLeast(0L)
        scheduleExactEnd(context, plannedEndWallMs)
        scheduleNext(context, remaining)
    }

    fun scheduleExactEnd(context: Context, plannedEndWallMs: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = plannedEndWallMs.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        val pi = buildEndPendingIntent(context)
        try {
            if (PermissionManager.isExactAlarmGranted(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } catch (_: Exception) {
                // Safe ignore
            }
        }
    }

    fun scheduleNext(context: Context, remainingMillis: Long) {
        if (remainingMillis <= 60_000L) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val delayMs = remainingMillis.coerceIn(60_000L, CHECK_INTERVAL_MS)
        val triggerAt = System.currentTimeMillis() + delayMs
        val pi = buildCheckPendingIntent(context)
        try {
            // Non-wakeup RTC avoids waking sleeping CPU every few minutes during 12h sessions.
            am.set(AlarmManager.RTC, triggerAt, pi)
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        try {
            am?.cancel(buildCheckPendingIntent(context))
            am?.cancel(buildEndPendingIntent(context))
        } catch (_: Exception) {
            // Safe ignore
        }
        dismissWarningNotification(context)
    }

    fun postAccountabilityNotification(context: Context, title: String, message: String) {
        postNotification(context, NOTIFICATION_ID_WARNING, title, message)
    }

    fun postCompletedNotification(context: Context) {
        val lang = (context.applicationContext as? FocusLockApp)?.container?.preferencesStore?.current()?.language ?: AppLanguage.SYSTEM
        val ss = AppStringsProvider.get(context, lang).session
        postNotification(
            context,
            NOTIFICATION_ID_COMPLETE,
            ss.notifCompleteTitle,
            ss.notifCompleteBody,
        )
    }

    fun dismissWarningNotification(context: Context) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIFICATION_ID_WARNING)
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun postNotification(context: Context, id: Int, title: String, message: String) {
        if (!PermissionManager.isNotificationGranted(context)) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureChannel(nm)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setColor(context.getColor(R.color.accent_orange))
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()

        try {
            nm.notify(id, notification)
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Session Protection & Completion",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Alerts you when a session finishes or protection is interrupted."
            setShowBadge(true)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildCheckPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SessionWatchdogReceiver::class.java).apply {
            action = SessionWatchdogReceiver.ACTION_WATCHDOG_CHECK
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_CHECK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildEndPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SessionWatchdogReceiver::class.java).apply {
            action = SessionWatchdogReceiver.ACTION_SESSION_EXPIRED
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_EXACT_END,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
