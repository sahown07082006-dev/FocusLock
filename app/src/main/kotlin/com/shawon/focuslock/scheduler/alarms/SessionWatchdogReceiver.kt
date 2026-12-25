package com.shawon.focuslock.scheduler.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.blocking.FocusAccessibilityService
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.services.FocusForegroundService
import com.shawon.focuslock.session.PomodoroManager
import com.shawon.focuslock.session.SessionWatchdog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SessionWatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != ACTION_WATCHDOG_CHECK && action != ACTION_SESSION_EXPIRED && action != ACTION_POMODORO_NEXT_CYCLE) return
        val app = context.applicationContext as? FocusLockApp ?: return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val container = app.container
                container.sessionCoordinator.awaitInitialRecovery()

                if (action == ACTION_POMODORO_NEXT_CYCLE) {
                    if (!container.sessionCoordinator.isSessionActive()) {
                        val next = PomodoroManager.advanceFromBreak(context)
                        if (next != null) {
                            container.sessionCoordinator.startSession(
                                durationMinutes = next.focusMinutes,
                                intention = "Pomodoro ${next.currentCycle}/${next.totalCycles}",
                            )
                        }
                    }
                    return@launch
                }

                if (action == ACTION_SESSION_EXPIRED) {
                    val finishedNow = container.sessionCoordinator.checkExpiryNow()
                    if (finishedNow) {
                        if (!container.sessionCoordinator.hasUiCollector()) {
                            SessionWatchdog.postCompletedNotification(context)
                        }
                    } else {
                        val remaining = container.sessionCoordinator.currentRemainingMillis()
                        if (container.sessionCoordinator.isSessionActive() && remaining > 0L) {
                            SessionWatchdog.scheduleExactEnd(
                                context,
                                System.currentTimeMillis() + remaining,
                            )
                        }
                    }
                    return@launch
                }

                val active = container.sessionRepository.getActiveOrRecoverySession()
                if (active == null || active.status.isTerminal) {
                    SessionWatchdog.cancel(context)
                    return@launch
                }

                val finishedNow = container.sessionCoordinator.checkExpiryNow()
                if (finishedNow) {
                    if (!container.sessionCoordinator.hasUiCollector()) {
                        SessionWatchdog.postCompletedNotification(context)
                    }
                    return@launch
                }

                val remaining = container.sessionCoordinator.currentRemainingMillis()
                val prefs = container.preferencesStore.current()
                val accLive = FocusAccessibilityService.isConnected.value
                val fgsLive = FocusForegroundService.isRunning.value
                val protectionMissing = !accLive || (!prefs.stealthModeNoFgs && !fgsLive)

                if (protectionMissing && remaining > 0L) {
                    val ss = AppStringsProvider.get(context, prefs.language).session
                    SessionWatchdog.postAccountabilityNotification(
                        context = context,
                        title = ss.notifPausedTitle,
                        message = String.format(ss.notifPausedFmt, TimeUtils.formatCountdown(remaining)),
                    )
                }

                SessionWatchdog.scheduleNext(context, remaining)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_WATCHDOG_CHECK = "com.shawon.focuslock.ACTION_WATCHDOG_CHECK"
        const val ACTION_SESSION_EXPIRED = "com.shawon.focuslock.ACTION_SESSION_EXPIRED"
        const val ACTION_POMODORO_NEXT_CYCLE = "com.shawon.focuslock.ACTION_POMODORO_NEXT_CYCLE"
    }
}
