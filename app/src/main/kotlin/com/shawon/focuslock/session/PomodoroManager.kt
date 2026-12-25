package com.shawon.focuslock.session

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.scheduler.alarms.SessionWatchdogReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PomodoroPhase { IDLE, FOCUS, BREAK }

data class PomodoroState(
    val phase: PomodoroPhase = PomodoroPhase.IDLE,
    val focusMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val totalCycles: Int = 4,
    val currentCycle: Int = 1,
    val breakEndWallMs: Long = 0L,
)

data class NextPomodoroCycle(
    val focusMinutes: Int,
    val currentCycle: Int,
    val totalCycles: Int,
)

object PomodoroManager {
    private const val PREFS_NAME = "focuslock_pomodoro"
    private const val KEY_PHASE = "phase"
    private const val KEY_FOCUS = "focus_min"
    private const val KEY_BREAK = "break_min"
    private const val KEY_TOTAL = "total_cycles"
    private const val KEY_CURRENT = "current_cycle"
    private const val KEY_BREAK_END = "break_end_wall_ms"
    private const val REQUEST_CODE_POMODORO = 5209

    private val lock = Any()
    private val _state = MutableStateFlow(PomodoroState())
    val state: StateFlow<PomodoroState> = _state.asStateFlow()

    fun load(context: Context): PomodoroState = synchronized(lock) {
        val s = read(context)
        _state.value = s
        s
    }

    fun start(context: Context, focusMinutes: Int, breakMinutes: Int, totalCycles: Int): NextPomodoroCycle {
        val next = PomodoroState(
            phase = PomodoroPhase.FOCUS,
            focusMinutes = focusMinutes.coerceIn(5, 180),
            breakMinutes = breakMinutes.coerceIn(1, 60),
            totalCycles = totalCycles.coerceIn(2, 12),
            currentCycle = 1,
            breakEndWallMs = 0L,
        )
        synchronized(lock) {
            cancelAlarm(context)
            write(context, next)
            _state.value = next
        }
        return NextPomodoroCycle(next.focusMinutes, 1, next.totalCycles)
    }

    fun onFocusCycleCompleted(context: Context): Boolean = synchronized(lock) {
        val cur = read(context)
        if (cur.phase != PomodoroPhase.FOCUS) return false
        if (cur.currentCycle >= cur.totalCycles) {
            clearLocked(context)
            return false
        }
        val breakEnd = System.currentTimeMillis() + cur.breakMinutes * 60_000L
        val next = cur.copy(phase = PomodoroPhase.BREAK, breakEndWallMs = breakEnd)
        write(context, next)
        _state.value = next
        scheduleBreakAlarm(context, breakEnd)
        return true
    }

    fun advanceFromBreak(context: Context): NextPomodoroCycle? = synchronized(lock) {
        val cur = read(context)
        if (cur.phase != PomodoroPhase.BREAK) return null
        val nextCycleNum = cur.currentCycle + 1
        if (nextCycleNum > cur.totalCycles) {
            clearLocked(context)
            return null
        }
        cancelAlarm(context)
        val next = cur.copy(phase = PomodoroPhase.FOCUS, currentCycle = nextCycleNum, breakEndWallMs = 0L)
        write(context, next)
        _state.value = next
        return NextPomodoroCycle(next.focusMinutes, nextCycleNum, next.totalCycles)
    }

    fun cancel(context: Context) = synchronized(lock) {
        clearLocked(context)
    }

    private fun clearLocked(context: Context) {
        cancelAlarm(context)
        val idle = PomodoroState()
        write(context, idle)
        _state.value = idle
    }

    private fun scheduleBreakAlarm(context: Context, triggerAtMs: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildPendingIntent(context)
        val safeTrigger = triggerAtMs.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        try {
            if (PermissionManager.isExactAlarmGranted(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
            }
        } catch (_: SecurityException) {
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi) }
        }
    }

    private fun cancelAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { am.cancel(buildPendingIntent(context)) }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SessionWatchdogReceiver::class.java).apply {
            action = SessionWatchdogReceiver.ACTION_POMODORO_NEXT_CYCLE
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_POMODORO,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun read(context: Context): PomodoroState {
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val phase = PomodoroPhase.entries.firstOrNull { it.name == p.getString(KEY_PHASE, null) } ?: PomodoroPhase.IDLE
        return PomodoroState(
            phase = phase,
            focusMinutes = p.getInt(KEY_FOCUS, 25).coerceIn(5, 180),
            breakMinutes = p.getInt(KEY_BREAK, 5).coerceIn(1, 60),
            totalCycles = p.getInt(KEY_TOTAL, 4).coerceIn(2, 12),
            currentCycle = p.getInt(KEY_CURRENT, 1).coerceIn(1, 12),
            breakEndWallMs = p.getLong(KEY_BREAK_END, 0L),
        )
    }

    private fun write(context: Context, s: PomodoroState) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_PHASE, s.phase.name)
            .putInt(KEY_FOCUS, s.focusMinutes)
            .putInt(KEY_BREAK, s.breakMinutes)
            .putInt(KEY_TOTAL, s.totalCycles)
            .putInt(KEY_CURRENT, s.currentCycle)
            .putLong(KEY_BREAK_END, s.breakEndWallMs)
            .commit()
    }
}
