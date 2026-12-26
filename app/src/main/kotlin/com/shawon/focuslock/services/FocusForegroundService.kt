package com.shawon.focuslock.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.MainActivity
import com.shawon.focuslock.R
import com.shawon.focuslock.blocking.AccessibilityAutoHeal
import com.shawon.focuslock.blocking.DetectionSource
import com.shawon.focuslock.blocking.FocusAccessibilityService
import com.shawon.focuslock.blocking.UsageStatsFallbackDetector
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.core.i18n.SessionStrings
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FocusForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var usageFallbackDetector: UsageStatsFallbackDetector? = null
    private var accMonitorJob: kotlinx.coroutines.Job? = null
    private var inForeground = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        val app = application as? FocusLockApp
        if (app == null) {
            ensureForegroundBeforeStop(0L)
            stopCleanly()
            return START_NOT_STICKY
        }

        val container = app.container
        val intentRemaining = intent?.getLongExtra(EXTRA_REMAINING_MS, -1L) ?: -1L
        val displayRemaining = if (intentRemaining >= 0L) {
            intentRemaining
        } else {
            container.sessionCoordinator.state.value.remainingMillis
        }

        if (!inForeground) {
            if (!startForegroundCompat(buildNotification(displayRemaining))) {
                stopCleanly()
                return START_NOT_STICKY
            }
        }

        when (action) {
            ACTION_STOP -> {
                stopCleanly()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                if (!container.sessionCoordinator.isSessionActive()) {
                    stopCleanly()
                    return START_NOT_STICKY
                }
                updateNotification(displayRemaining)
                syncUsageFallback(container)
                return START_STICKY
            }
            else -> {
                _isRunning.value = true
                container.protectionStatusManager.refresh()
                startAccessibilityMonitor(container)
                if (container.sessionCoordinator.isSessionActive()) {
                    updateNotification(displayRemaining)
                    syncUsageFallback(container)
                } else {
                    serviceScope.launch {
                        val activeRecord = withContext(Dispatchers.IO) {
                            container.sessionRepository.getActiveOrRecoverySession()
                        }
                        if (activeRecord == null || activeRecord.status.isTerminal) {
                            withContext(Dispatchers.Main) { stopCleanly() }
                        } else {
                            container.sessionCoordinator.recoverIfNeeded()
                            withContext(Dispatchers.Main) { syncUsageFallback(container) }
                        }
                    }
                }
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        accMonitorJob?.cancel()
        accMonitorJob = null
        usageFallbackDetector?.stop()
        usageFallbackDetector = null
        serviceScope.cancel()
        inForeground = false
        _isRunning.value = false
        (application as? FocusLockApp)?.container?.let { container ->
            container.blockingController.dismissOverlay()
            container.protectionStatusManager.refresh()
        }
        super.onDestroy()
    }

    private fun startAccessibilityMonitor(container: AppContainer) {
        if (accMonitorJob?.isActive == true) return
        accMonitorJob = serviceScope.launch {
            FocusAccessibilityService.isConnected.collect {
                syncUsageFallback(container)
                container.protectionStatusManager.refresh()
            }
        }
    }

    private fun syncUsageFallback(container: AppContainer) {
        val accConnected = FocusAccessibilityService.isConnected.value
        if (!accConnected) {
            serviceScope.launch(Dispatchers.IO) {
                AccessibilityAutoHeal.ensureEnabledIfPermitted(this@FocusForegroundService)
            }
        }
        val needFallback = container.preferencesStore.current().usageFallbackEnabled &&
            !accConnected &&
            PermissionManager.isUsageAccessGranted(this)

        if (needFallback) {
            if (usageFallbackDetector == null) {
                usageFallbackDetector = UsageStatsFallbackDetector(
                    context = this,
                    scope = serviceScope,
                    onForegroundPackage = { pkg ->
                        container.blockingController.onForegroundPackageDetected(
                            packageName = pkg,
                            source = DetectionSource.USAGE_STATS_FALLBACK,
                        )
                    },
                )
            }
            usageFallbackDetector?.start()
        } else {
            usageFallbackDetector?.stop()
        }
    }

    private fun ensureForegroundBeforeStop(remainingMillis: Long) {
        if (!inForeground) {
            startForegroundCompat(buildNotification(remainingMillis))
        }
    }

    private fun startForegroundCompat(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            inForeground = true
            true
        } catch (_: Exception) {
            inForeground = false
            false
        }
    }

    private fun updateNotification(remainingMillis: Long) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.notify(NOTIFICATION_ID, buildNotification(remainingMillis))
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun buildNotification(remainingMillis: Long): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val formatted = TimeUtils.formatCountdown(remainingMillis)
        val container = (application as? FocusLockApp)?.container
        val lang = container?.preferencesStore?.current()?.language ?: AppLanguage.SYSTEM
        val ss = AppStringsProvider.get(this, lang).session
        val health = container?.protectionStatusManager?.health?.value
        val contentText = when {
            health?.status?.isFullyProtected == true -> String.format(ss.notifProtectedFmt, formatted)
            else -> String.format(ss.notifLimitedFmt, formatted)
        }

        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setColor(getColor(R.color.accent_orange))
            .setContentTitle("FocusLock")
            .setContentText(contentText)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .build()
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val lang = (application as? FocusLockApp)?.container?.preferencesStore?.current()?.language ?: AppLanguage.SYSTEM
        val ss: SessionStrings = AppStringsProvider.get(this, lang).session
        val channel = NotificationChannel(
            CHANNEL_ID,
            ss.notifChannelName,
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = ss.notifChannelDesc
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun stopCleanly() {
        usageFallbackDetector?.stop()
        inForeground = false
        _isRunning.value = false
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
            // Safe ignore
        }
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
            // Safe ignore
        }
        stopSelf()
    }

    companion object {
        const val ACTION_START = "com.shawon.focuslock.ACTION_START_SESSION_SERVICE"
        const val ACTION_UPDATE = "com.shawon.focuslock.ACTION_UPDATE_SESSION_SERVICE"
        const val ACTION_STOP = "com.shawon.focuslock.ACTION_STOP_SESSION_SERVICE"
        const val EXTRA_REMAINING_MS = "extra_remaining_ms"

        private const val CHANNEL_ID = "focuslock_session_channel"
        private const val NOTIFICATION_ID = 4101

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }
}
