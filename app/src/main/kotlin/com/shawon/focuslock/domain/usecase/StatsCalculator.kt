package com.shawon.focuslock.domain.usecase

import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.DailyFocusSummary
import com.shawon.focuslock.domain.model.FocusStatistics
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus
import java.util.Calendar
import java.util.TimeZone

object StatsCalculator {

    private class MutableDayAgg {
        var totalFocusedMs: Long = 0L
        var completedSessions: Int = 0
        var earlyExitSessions: Int = 0
        var interruptedSessions: Int = 0
    }

    /**
     * Derives every metric directly from persisted session records.
     * - Only terminal sessions contribute to history totals.
     * - Overnight sessions split their focused duration accurately across local calendar days.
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

        val dayBuckets = HashMap<String, MutableDayAgg>()
        var totalFocusedMs = 0L
        var completedSessionsCount = 0
        var completedDurationSumMs = 0L

        for (session in terminalSessions) {
            val safeElapsed = session.actualElapsedMs.coerceAtLeast(0L)
            totalFocusedMs += safeElapsed

            val splits = splitDurationByDay(
                startWallMs = session.startWallMs,
                endWallMs = session.completedWallMs ?: (session.startWallMs + safeElapsed),
                totalElapsedMs = safeElapsed,
                fallbackDayKey = session.dayKey,
                timeZone = timeZone,
            )
            for ((splitDay, splitMs) in splits) {
                dayBuckets.getOrPut(splitDay) { MutableDayAgg() }.totalFocusedMs += splitMs
            }

            val countDayKey = splits.lastOrNull()?.first ?: session.dayKey
            val countAgg = dayBuckets.getOrPut(countDayKey) { MutableDayAgg() }
            when (session.status) {
                SessionStatus.COMPLETED -> {
                    countAgg.completedSessions += 1
                    completedSessionsCount += 1
                    completedDurationSumMs += safeElapsed
                }
                SessionStatus.CANCELLED -> countAgg.earlyExitSessions += 1
                SessionStatus.INTERRUPTED -> countAgg.interruptedSessions += 1
                else -> Unit
            }
        }

        val dailyMap = HashMap<String, DailyFocusSummary>(dayBuckets.size)
        var bestDayKey: String? = null
        var bestDayMs = 0L
        var towerFloors = 0

        for ((dayKey, agg) in dayBuckets) {
            val goalMet = agg.completedSessions > 0 && agg.totalFocusedMs >= qualifyingMs
            if (goalMet) towerFloors += 1

            if (agg.totalFocusedMs > bestDayMs) {
                bestDayMs = agg.totalFocusedMs
                bestDayKey = dayKey
            }

            dailyMap[dayKey] = DailyFocusSummary(
                dayKey = dayKey,
                totalFocusedMs = agg.totalFocusedMs,
                completedSessions = agg.completedSessions,
                earlyExitSessions = agg.earlyExitSessions,
                interruptedSessions = agg.interruptedSessions,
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

    internal fun splitDurationByDay(
        startWallMs: Long,
        endWallMs: Long,
        totalElapsedMs: Long,
        fallbackDayKey: String,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<Pair<String, Long>> {
        if (totalElapsedMs <= 0L) return listOf(fallbackDayKey to 0L)
        if (startWallMs <= 0L || endWallMs <= startWallMs) return listOf(fallbackDayKey to totalElapsedMs)

        val startKey = TimeUtils.dayKeyFromMillis(startWallMs, timeZone)
        val endKey = TimeUtils.dayKeyFromMillis(endWallMs, timeZone)
        if (startKey == endKey) return listOf(startKey to totalElapsedMs)

        val rawParts = ArrayList<Pair<String, Long>>(4)
        var cursorMs = startWallMs
        val cal = Calendar.getInstance(timeZone)
        var safety = 0

        while (cursorMs < endWallMs && safety < 10) {
            safety += 1
            val key = TimeUtils.dayKeyFromMillis(cursorMs, timeZone)
            cal.timeInMillis = cursorMs
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val nextMidnight = cal.timeInMillis
            val chunkEnd = minOf(endWallMs, if (nextMidnight > cursorMs) nextMidnight else endWallMs)
            val chunkMs = (chunkEnd - cursorMs).coerceAtLeast(0L)
            if (chunkMs > 0L) rawParts.add(key to chunkMs)
            if (chunkEnd <= cursorMs) break
            cursorMs = chunkEnd
        }

        if (rawParts.isEmpty()) return listOf(startKey to totalElapsedMs)
        val rawSum = rawParts.sumOf { it.second }.coerceAtLeast(1L)
        if (rawSum == totalElapsedMs) return rawParts

        var allocated = 0L
        return rawParts.mapIndexed { idx, (key, ms) ->
            if (idx == rawParts.lastIndex) {
                key to (totalElapsedMs - allocated).coerceAtLeast(0L)
            } else {
                val scaled = ((ms.toDouble() / rawSum.toDouble()) * totalElapsedMs.toDouble()).toLong().coerceAtLeast(0L)
                allocated += scaled
                key to scaled
            }
        }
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
