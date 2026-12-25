package com.shawon.focuslock

import com.shawon.focuslock.domain.model.SessionExitReason
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus
import com.shawon.focuslock.domain.usecase.StatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class StatsCalculatorTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun utcMillis(year: Int, month1: Int, day: Int, hour: Int, min: Int): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, month1 - 1, day, hour, min, 0)
        }.timeInMillis
    }

    @Test
    fun overnightSessionSplitsAcrossTwoCalendarDays() {
        val start = utcMillis(2026, 12, 24, 23, 0)
        val end = utcMillis(2026, 12, 25, 1, 0) // 2 hours total: 1h Dec 24, 1h Dec 25
        val twoHours = 2 * 60 * 60_000L

        val splits = StatsCalculator.splitDurationByDay(start, end, twoHours, "2026-12-24", utc)
        assertEquals(2, splits.size)
        assertEquals("2026-12-24", splits[0].first)
        assertEquals(60 * 60_000L, splits[0].second)
        assertEquals("2026-12-25", splits[1].first)
        assertEquals(60 * 60_000L, splits[1].second)
    }

    @Test
    fun streakAndTowerCountQualifyingDaysAccurately() {
        val d1Start = utcMillis(2026, 12, 24, 10, 0)
        val d2Start = utcMillis(2026, 12, 25, 10, 0)
        val sessions = listOf(
            SessionRecord(
                id = "s1",
                startWallMs = d1Start,
                startElapsedMs = 0L,
                plannedDurationMs = 30 * 60_000L,
                plannedEndWallMs = d1Start + 30 * 60_000L,
                actualElapsedMs = 30 * 60_000L,
                completedWallMs = d1Start + 30 * 60_000L,
                status = SessionStatus.COMPLETED,
                exitReason = SessionExitReason.COMPLETED,
                dayKey = "2026-12-24",
            ),
            SessionRecord(
                id = "s2",
                startWallMs = d2Start,
                startElapsedMs = 0L,
                plannedDurationMs = 45 * 60_000L,
                plannedEndWallMs = d2Start + 45 * 60_000L,
                actualElapsedMs = 45 * 60_000L,
                completedWallMs = d2Start + 45 * 60_000L,
                status = SessionStatus.COMPLETED,
                exitReason = SessionExitReason.COMPLETED,
                dayKey = "2026-12-25",
            ),
        )

        val stats = StatsCalculator.calculate(
            sessions = sessions,
            qualifyingMinutesPerDay = 15,
            todayDayKey = "2026-12-25",
            timeZone = utc,
        )
        assertEquals(2, stats.currentStreakDays)
        assertEquals(2, stats.longestStreakDays)
        assertEquals(2, stats.towerFloors)
        assertEquals("2026-12-25", stats.bestDayKey)
        assertEquals(45 * 60_000L, stats.bestDayMs)
        assertTrue(stats.totalFocusedMs == 75 * 60_000L)
    }
}
