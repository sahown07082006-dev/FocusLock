package com.shawon.focuslock.scheduler.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shawon.focuslock.FocusLockApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RoutineAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_ROUTINE_TRIGGER) return
        val routineId = intent.getStringExtra(EXTRA_ROUTINE_ID) ?: return
        val app = context.applicationContext as? FocusLockApp ?: return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                app.container.routineSchedulerEngine.handleAlarmTrigger(routineId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_ROUTINE_TRIGGER = "com.shawon.focuslock.ACTION_ROUTINE_TRIGGER"
        const val EXTRA_ROUTINE_ID = "extra_routine_id"
    }
}
