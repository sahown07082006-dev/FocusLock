package com.shawon.focuslock.domain.usecase

import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.DailyFocusSummary
import com.shawon.focuslock.domain.model.FocusStatistics
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus
import java.util.TimeZone

object StatsCalculator {

    /**
     * Derives every metric directly from persisted session records.
     * - Only terminal sessions contribute to history totals.
     * - Best Focus Day (duration) is tracked separately from Longest Streak (days).
     * - Tower floors count distinct qualifying days (at least 1 completed session
     *   and at least [qualifyingMinutesPerDay] focused minutes), preventing duplicates.
     */
    fun calculate(
        sessions: List<SessionRecord>,
        qualifyingMinutesPerDay: Int = 15,
        todayDayKey: String = TimeUtils.todayDayKey(),
        historyDays: Int = 14,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): FocusStatistics {
        val safeQualifyingMinutes = qualifyingMinutesPerDay.coerceAtLeast(1)
        val qualifyingMs = safeQualifyingMinutes * 60_000L

        val terminalSessions = sessions.filter { it.status.isTerminal }
        if (terminalSessions.isEmpty()) {
            val emptyHistory = (historyDays - 1 downTo 0).map { offset ->
                DailyFocusSummary(
                    dayKey = TimeUtils.dayKeyOffset(todayDayKey, -offset, timeZone),
                    totalFocusedMs = 0L,
                    completedSessions = 0,
                    earlyExitSessions = 0,
                    interruptedSessions = 0,
                    goalMet = false,
                )
            }
            return FocusStatistics(
                qualifyingMinutesPerDay = safeQualifyingMinutes,
                dailyHistory = emptyHistory,
            )
        }

        val byDay = terminalSessions.groupBy { it.dayKey }
        val dailyMap = HashMap<String, DailyFocusSummary>(byDay.size)

        var totalFocusedMs = 0L
        var completedSessionsCount = 0
        var completedDurationSumMs = 0L
        var bestDayKey: String? = null
        var bestDayMs = 0L
        var towerFloors = 0

        for ((dayKey, daySessions) in byDay) {
            var dayMs = 0L
            var dayCompleted = 0
            var dayEarlyExit = 0
            var dayInterrupted = 0

            for (session in daySessions) {
                val safeElapsed = session.actualElapsedMs.coerceAtLeast(0L)
                dayMs += safeElapsed
                totalFocusedMs += safeElapsed
                when (session.status) {
                    SessionStatus.COMPLETED -> {
                        dayCompleted += 1
                        completedSessionsCount += 1
                        completedDurationSumMs += safeElapsed
                    }
                    SessionStatus.CANCELLED -> dayEarlyExit += 1
                    SessionStatus.INTERRUPTED -> dayInterrupted += 1
                    else -> Unit
                }
            }

            val goalMet = dayCompleted > 0 && dayMs >= qualifyingMs
            if (goalMet) towerFloors += 1

            if (dayMs > bestDayMs) {
                bestDayMs = dayMs
                bestDayKey = dayKey
            }

            dailyMap[dayKey] = DailyFocusSummary(
                dayKey = dayKey,
                totalFocusedMs = dayMs,
                completedSessions = dayCompleted,
                earlyExitSessions = dayEarlyExit,
                interruptedSessions = dayInterrupted,
                goalMet = goalMet,
            )
        }

        val qualifyingDaysSorted = dailyMap.values
            .filter { it.goalMet }
            .map { it.dayKey }
            .sorted()

        val longestStreak = computeLongestStreak(qualifyingDaysSorted, timeZone)
        val currentStreak = computeCurrentStreak(
            qualifyingDaySet = qualifyingDaysSorted.toSet(),
            todayDayKey = todayDayKey,
            timeZone = timeZone,
        )

        val todayFocusedMs = dailyMap[todayDayKey]?.totalFocusedMs ?: 0L
        var weeklyFocusedMs = 0L
        for (offset in 0 until 7) {
            val key = TimeUtils.dayKeyOffset(todayDayKey, -offset, timeZone)
            weeklyFocusedMs += dailyMap[key]?.totalFocusedMs ?: 0L
        }

        val history = (historyDays - 1 downTo 0).map { offset ->
            val key = TimeUtils.dayKeyOffset(todayDayKey, -offset, timeZone)
            dailyMap[key] ?: DailyFocusSummary(
                dayKey = key,
                totalFocusedMs = 0L,
                completedSessions = 0,
                earlyExitSessions = 0,
                interruptedSessions = 0,
                goalMet = false,
            )
        }

        val averageSessionMs = if (completedSessionsCount > 0) {
            completedDurationSumMs / completedSessionsCount
        } else {
            0L
        }

        return FocusStatistics(
            todayFocusedMs = todayFocusedMs,
            weeklyFocusedMs = weeklyFocusedMs,
            totalFocusedMs = totalFocusedMs,
            completedSessions = completedSessionsCount,
            averageSessionMs = averageSessionMs,
            bestDayKey = bestDayKey,
            bestDayMs = bestDayMs,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            towerFloors = towerFloors,
            qualifyingMinutesPerDay = safeQualifyingMinutes,
            dailyHistory = history,
        )
    }

    private fun computeLongestStreak(sortedDayKeys: List<String>, timeZone: TimeZone): Int {
        if (sortedDayKeys.isEmpty()) return 0
        var longest = 1
        var run = 1
        for (i in 1 until sortedDayKeys.size) {
            val expectedNext = TimeUtils.dayKeyOffset(sortedDayKeys[i - 1], 1, timeZone)
            if (sortedDayKeys[i] == expectedNext) {
                run += 1
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }
        return longest
    }

    private fun computeCurrentStreak(
        qualifyingDaySet: Set<String>,
        todayDayKey: String,
        timeZone: TimeZone,
    ): Int {
        if (qualifyingDaySet.isEmpty()) return 0
        val startKey = when {
            todayDayKey in qualifyingDaySet -> todayDayKey
            TimeUtils.dayKeyOffset(todayDayKey, -1, timeZone) in qualifyingDaySet ->
                TimeUtils.dayKeyOffset(todayDayKey, -1, timeZone)
            else -> return 0
        }
        var streak = 0
        var cursor = startKey
        while (cursor in qualifyingDaySet) {
            streak += 1
            cursor = TimeUtils.dayKeyOffset(cursor, -1, timeZone)
        }
        return streak
    }
}
