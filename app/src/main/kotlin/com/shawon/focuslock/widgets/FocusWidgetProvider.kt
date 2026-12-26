package com.shawon.focuslock.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.MainActivity
import com.shawon.focuslock.R
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.usecase.StatsCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_QUICK_START -> {
                val app = context.applicationContext as? FocusLockApp ?: return
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
                    try {
                        app.container.sessionCoordinator.awaitInitialRecovery()
                        if (!app.container.sessionCoordinator.isSessionActive()) {
                            val prefs = app.container.preferencesStore.current()
                            val hasBlocking = PermissionManager.isAccessibilityEnabledInSettings(context) ||
                                PermissionManager.isUsageAccessGranted(context)
                            val emptyBlocklist = prefs.blockingMode == BlockingMode.BLOCKLIST && prefs.blockedPackages.isEmpty()
                            if (!hasBlocking || emptyBlocklist || app.container.sessionCoordinator.state.value.needsRecovery) {
                                val open = Intent(context, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                                context.startActivity(open)
                            } else {
                                val mins = prefs.defaultDurationMinutes.coerceIn(5, 720)
                                app.container.sessionCoordinator.startSession(mins)
                            }
                        }
                        requestRefresh(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_REFRESH -> requestRefresh(context)
        }
    }

    companion object {
        const val ACTION_QUICK_START = "com.shawon.focuslock.WIDGET_QUICK_START"
        const val ACTION_REFRESH = "com.shawon.focuslock.WIDGET_REFRESH"

        fun requestRefresh(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, FocusWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateAll(appCtx, manager, ids)
            }
        }

        private fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val app = context.applicationContext as? FocusLockApp
            val container = app?.container
            val prefs = container?.preferencesStore?.current()
            val active = container?.sessionCoordinator?.isSessionActive() == true
            val remaining = if (active) container?.sessionCoordinator?.currentRemainingMillis() ?: 0L else 0L
            val stats = if (container != null && prefs != null) {
                StatsCalculator.calculate(
                    sessions = container.sessionRepository.history.value,
                    qualifyingMinutesPerDay = prefs.qualifyingMinutesPerDay,
                )
            } else {
                null
            }
            val goalMin = (prefs?.dailyGoalMinutes ?: 60).coerceAtLeast(1)
            val todayMin = ((stats?.todayFocusedMs ?: 0L) / 60_000L).toInt()
            val streak = stats?.currentStreakDays ?: 0
            val defaultMin = prefs?.defaultDurationMinutes ?: 25

            val openIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val openPi = PendingIntent.getActivity(
                context,
                6101,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val startIntent = Intent(context, FocusWidgetProvider::class.java).apply {
                action = ACTION_QUICK_START
            }
            val startPi = PendingIntent.getBroadcast(
                context,
                6102,
                startIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_focus)
                if (active) {
                    views.setTextViewText(R.id.widget_primary, TimeUtils.formatCountdown(remaining))
                    views.setTextViewText(R.id.widget_subtitle, "${streak}d streak • Focus active")
                    views.setTextViewText(R.id.widget_action_btn, "Open")
                    views.setOnClickPendingIntent(R.id.widget_action_btn, openPi)
                } else {
                    views.setTextViewText(R.id.widget_primary, "${todayMin}m / ${goalMin}m")
                    views.setTextViewText(R.id.widget_subtitle, "${streak}d streak • Ready")
                    views.setTextViewText(R.id.widget_action_btn, "${defaultMin}m")
                    views.setOnClickPendingIntent(R.id.widget_action_btn, startPi)
                }
                views.setOnClickPendingIntent(R.id.widget_root, openPi)
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
