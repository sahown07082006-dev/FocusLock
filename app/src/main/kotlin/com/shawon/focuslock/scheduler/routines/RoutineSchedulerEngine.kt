package com.shawon.focuslock.scheduler.routines

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.data.local.datastore.PreferencesStore
import com.shawon.focuslock.data.repository.RoutineRepository
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.Routine
import com.shawon.focuslock.domain.model.RoutineMissedPolicy
import com.shawon.focuslock.scheduler.alarms.RoutineAlarmReceiver
import com.shawon.focuslock.session.SessionCoordinator
import java.util.Calendar
import java.util.TimeZone

data class ActiveRoutineWindow(
    val routine: Routine,
    val startDayKey: String,
    val remainingMinutes: Int,
)

data class RoutineOverlapWarning(
    val firstRoutineName: String,
    val secondRoutineName: String,
    val dayLabel: String,
)

class RoutineSchedulerEngine(
    private val context: Context,
    private val routineRepository: RoutineRepository,
    private val preferencesStore: PreferencesStore,
    private val sessionCoordinator: SessionCoordinator,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleAllEnabled() {
        val routines = routineRepository.routines.value
        val now = System.currentTimeMillis()
        for (routine in routines) {
            if (routine.enabled && routine.repeatDays.isNotEmpty() && routine.durationMinutes > 0) {
                scheduleRoutine(routine, now)
            } else {
                cancelRoutine(routine.id)
            }
        }
    }

    fun scheduleRoutine(routine: Routine, nowMillis: Long = System.currentTimeMillis()) {
        cancelRoutine(routine.id)
        if (!routine.enabled || routine.repeatDays.isEmpty() || routine.durationMinutes <= 0) return
        val nextTrigger = computeNextTriggerMillis(routine, nowMillis) ?: return
        val am = alarmManager ?: return
        val pendingIntent = buildPendingIntent(routine.id)

        try {
            if (PermissionManager.isExactAlarmGranted(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pendingIntent)
            }
        } catch (_: SecurityException) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pendingIntent)
            } catch (_: Exception) {
                // Safe ignore on OEM restrictions
            }
        }
    }

    fun cancelRoutine(routineId: String) {
        val am = alarmManager ?: return
        val pendingIntent = buildPendingIntent(routineId)
        try {
            am.cancel(pendingIntent)
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    suspend fun handleAlarmTrigger(routineId: String, nowMillis: Long = System.currentTimeMillis()) {
        sessionCoordinator.awaitInitialRecovery()
        routineRepository.refresh()
        val routine = routineRepository.routines.value.firstOrNull { it.id == routineId } ?: return
        if (!routine.enabled) {
            cancelRoutine(routineId)
            return
        }

        val todayKey = TimeUtils.dayKeyFromMillis(nowMillis)
        val todayIso = TimeUtils.currentDayOfWeekIso(nowMillis)

        if (routine.lastTriggeredDayKey == todayKey || todayIso !in routine.repeatDays) {
            scheduleRoutine(routine, nowMillis + 60_000L)
            return
        }

        routineRepository.markTriggered(routine.id, todayKey)
        val updatedRoutine = routine.copy(lastTriggeredDayKey = todayKey)
        scheduleRoutine(updatedRoutine, nowMillis + 60_000L)

        if (sessionCoordinator.isSessionActive()) return

        val fallback = if (routine.blockingMode == BlockingMode.BLOCKLIST) {
            preferencesStore.current().blockedPackages
        } else {
            preferencesStore.current().allowedPackages
        }
        val targetPkgs = if (routine.allowedPackages.isNotEmpty()) routine.allowedPackages else fallback
        sessionCoordinator.startSession(
            durationMinutes = routine.durationMinutes,
            allowedPackagesOverride = targetPkgs,
            routineId = routine.id,
            blockingModeOverride = routine.blockingMode,
        )
    }

    suspend fun handleBootOrTimeChange(nowMillis: Long = System.currentTimeMillis()) {
        sessionCoordinator.awaitInitialRecovery()
        routineRepository.refresh()
        val policy = preferencesStore.current().routineMissedPolicy
        if (policy == RoutineMissedPolicy.RESUME_IF_IN_WINDOW && !sessionCoordinator.isSessionActive()) {
            val window = findActiveWindowNow(routineRepository.routines.value, nowMillis)
            if (window != null && window.routine.lastTriggeredDayKey != window.startDayKey) {
                routineRepository.markTriggered(window.routine.id, window.startDayKey)
                val fallback = if (window.routine.blockingMode == BlockingMode.BLOCKLIST) {
                    preferencesStore.current().blockedPackages
                } else {
                    preferencesStore.current().allowedPackages
                }
                val targetPkgs = if (window.routine.allowedPackages.isNotEmpty()) window.routine.allowedPackages else fallback
                sessionCoordinator.startSession(
                    durationMinutes = window.remainingMinutes,
                    allowedPackagesOverride = targetPkgs,
                    routineId = window.routine.id,
                    blockingModeOverride = window.routine.blockingMode,
                )
            }
        }
        scheduleAllEnabled()
    }

    fun computeNextTriggerMillis(
        routine: Routine,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long? {
        if (!routine.enabled || routine.repeatDays.isEmpty()) return null
        val baseCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }

        for (dayOffset in 0..7) {
            val candidate = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, routine.startHour.coerceIn(0, 23))
                set(Calendar.MINUTE, routine.startMinute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val isoDay = TimeUtils.currentDayOfWeekIso(candidate.timeInMillis, timeZone)
            if (isoDay !in routine.repeatDays) continue

            val candidateDayKey = TimeUtils.dayKeyFromMillis(candidate.timeInMillis, timeZone)
            if (candidate.timeInMillis <= nowMillis + 5_000L) continue
            if (dayOffset == 0 && routine.lastTriggeredDayKey == candidateDayKey) continue

            return candidate.timeInMillis
        }
        return null
    }

    fun findActiveWindowNow(
        routines: List<Routine>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ActiveRoutineWindow? {
        for (dayOffset in listOf(0, -1)) {
            val refCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val startIso = TimeUtils.currentDayOfWeekIso(refCal.timeInMillis, timeZone)
            val startDayKey = TimeUtils.dayKeyFromMillis(refCal.timeInMillis, timeZone)

            for (routine in routines) {
                if (!routine.enabled || startIso !in routine.repeatDays) continue
                if (routine.lastTriggeredDayKey == startDayKey) continue
                val startCal = (refCal.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, routine.startHour.coerceIn(0, 23))
                    set(Calendar.MINUTE, routine.startMinute.coerceIn(0, 59))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val startMs = startCal.timeInMillis
                val endMs = startMs + routine.durationMinutes.coerceAtLeast(1) * 60_000L
                if (nowMillis in startMs until endMs) {
                    val remainingMin = (((endMs - nowMillis) + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
                    return ActiveRoutineWindow(routine, startDayKey, remainingMin)
                }
            }
        }
        return null
    }

    fun findOverlaps(candidate: Routine, existing: List<Routine>): List<RoutineOverlapWarning> {
        if (!candidate.enabled) return emptyList()
        val warnings = mutableListOf<RoutineOverlapWarning>()
        val candIntervals = weeklyIntervalsMinutes(candidate)

        for (other in existing) {
            if (!other.enabled || other.id == candidate.id) continue
            val otherIntervals = weeklyIntervalsMinutes(other)
            val conflictDay = findFirstOverlappingDay(candIntervals, otherIntervals)
            if (conflictDay != null) {
                warnings.add(
                    RoutineOverlapWarning(
                        firstRoutineName = candidate.name,
                        secondRoutineName = other.name,
                        dayLabel = TimeUtils.dayFullShortLabel(conflictDay),
                    ),
                )
            }
        }
        return warnings
    }

    private fun weeklyIntervalsMinutes(routine: Routine): List<Pair<Int, Int>> {
        val duration = routine.durationMinutes.coerceIn(1, 1440)
        val startOffset = routine.startHour * 60 + routine.startMinute
        val weekTotal = 7 * 1440
        val intervals = mutableListOf<Pair<Int, Int>>()
        for (isoDay in routine.repeatDays) {
            if (isoDay !in 1..7) continue
            val s = (isoDay - 1) * 1440 + startOffset
            val e = s + duration
            if (e <= weekTotal) {
                intervals.add(s to e)
            } else {
                intervals.add(s to weekTotal)
                intervals.add(0 to (e - weekTotal))
            }
        }
        return intervals
    }

    private fun findFirstOverlappingDay(
        a: List<Pair<Int, Int>>,
        b: List<Pair<Int, Int>>,
    ): Int? {
        for ((s1, e1) in a) {
            for ((s2, e2) in b) {
                val overlapStart = maxOf(s1, s2)
                val overlapEnd = minOf(e1, e2)
                if (overlapStart < overlapEnd) {
                    return ((overlapStart / 1440) % 7) + 1
                }
            }
        }
        return null
    }

    private fun buildPendingIntent(routineId: String): PendingIntent {
        val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
            action = RoutineAlarmReceiver.ACTION_ROUTINE_TRIGGER
            putExtra(RoutineAlarmReceiver.EXTRA_ROUTINE_ID, routineId)
        }
        val requestCode = REQUEST_CODE_OFFSET + (routineId.hashCode() and 0x0FFF_FFFF)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val REQUEST_CODE_OFFSET = 10_000
    }
}
