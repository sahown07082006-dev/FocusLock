package com.shawon.focuslock.scheduler.alarms

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.blocking.AccessibilityAutoHeal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val relevant = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!relevant) return

        val app = context.applicationContext as? FocusLockApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val active = app.container.sessionRepository.getActiveOrRecoverySession()
                if (active != null && !active.status.isTerminal) {
                    AccessibilityAutoHeal.ensureEnabledIfPermitted(context)
                }
                // Recover active session FIRST and await completion before handling routines.
                app.container.sessionCoordinator.recoverNow()
                app.container.routineSchedulerEngine.handleBootOrTimeChange()
                app.container.protectionStatusManager.refresh()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
