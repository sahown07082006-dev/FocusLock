package com.shawon.focuslock.features.insights

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

object InsightsGuidance {

    val insightsDefinition = TourDefinition(
        tourId = TourId.INSIGHTS,
        learnInfo = ScreenLearnInfo(
            title = "Insights & History",
            purpose = "Inspect your daily focus history over the last 7 or 14 days and review how recent sessions ended.",
            keyPoints = listOf(
                "Only terminal sessions (Done, Parachute, Ended, or Interrupted) are included in totals and charts.",
                "Green bars mark days where you completed at least one session and met your qualifying daily focus threshold.",
                "Tap any bar on the chart to inspect that exact date's focused duration and goal status.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "i_range",
                targetId = "insights_range",
                title = "7-Day & 14-Day Range",
                description = "Switch between the past week and past two weeks to compare recent daily consistency and view the total focused time for that window.",
            ),
            TourStep(
                id = "i_chart",
                targetId = "insights_chart",
                title = "Interactive Daily Chart",
                description = "Bars show focused duration per day — green bars met your goal, while accent bars show partial focus. Tap any bar to view the exact date and minutes above the chart.",
            ),
            TourStep(
                id = "i_metrics",
                targetId = "insights_metrics",
                title = "Totals & Session Averages",
                description = "Summarizes your 7-day total, all-time focused time, number of completed sessions, and average length across completed sessions.",
            ),
            TourStep(
                id = "i_recent",
                targetId = "insights_recent",
                title = "Recent Sessions Log",
                description = "Shows your latest 15 finished sessions with focused vs planned duration and status (Done, Parachute, Ended, or Interrupted).",
            ),
        ),
    )

    val progressDefinition = TourDefinition(
        tourId = TourId.PROGRESS,
        learnInfo = ScreenLearnInfo(
            title = "Progress & Focus Tower",
            purpose = "Track consecutive qualifying days, daily goal completion, remaining Parachute tokens, and your growing Focus Tower.",
            keyPoints = listOf(
                "A day counts toward your streak and adds 1 Focus Tower floor once you finish at least 1 completed session and reach the daily qualifying minutes.",
                "Your Best Day tracks your highest single-day focus duration, separate from Longest Streak (consecutive qualifying days).",
                "Parachute tokens refill automatically by +1 each new calendar day up to your configured maximum.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "p_streak",
                targetId = "progress_streak",
                title = "Current Day Streak",
                description = "Counts consecutive qualifying days up to today (or yesterday if today isn't completed yet). The ring fills relative to your all-time longest streak.",
            ),
            TourStep(
                id = "p_goal",
                targetId = "progress_daily_goal",
                title = "Daily Goal & Best Day",
                description = "Tracks today's focused minutes against your Daily focus goal (adjustable in Settings → Focus), alongside your highest-focus single day on record.",
            ),
            TourStep(
                id = "p_meta",
                targetId = "progress_longest_parachute",
                title = "Longest Streak & Parachutes",
                description = "Shows your best consecutive-day streak and how many Emergency Exit Parachute tokens remain today (refills +1 daily when below max).",
            ),
            TourStep(
                id = "p_tower",
                targetId = "progress_tower",
                title = "Interactive Focus Tower",
                description = "Each qualifying day builds one floor of your tower. Tap any floor block to inspect which date earned it and how long you focused that day.",
            ),
        ),
    )
}
