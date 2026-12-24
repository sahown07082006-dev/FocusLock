package com.shawon.focuslock.features.home

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

object HomeGuidance {

    val homeDefinition = TourDefinition(
        tourId = TourId.HOME,
        learnInfo = ScreenLearnInfo(
            title = "Home Screen",
            purpose = "Start manual focus sessions of any length from 1 minute to 72 hours, choose allowed Essential apps beforehand, and monitor today's focus goal.",
            keyPoints = listOf(
                "Drag around the circular dial or slide the tick ruler below for 5m–120m; tap the center of the dial to type any custom duration up to 72 hours (4320m).",
                "Select your Essential apps before tapping Start Focus — once a session begins, adding new apps is locked until it finishes.",
                "The top status badge checks live Accessibility, Overlay, and Usage Access readiness so you know whether blocking is active.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "h_recovery",
                targetId = "home_recovery_card",
                title = "Interrupted Session Recovery",
                description = "A previous session was interrupted (such as by a clock change or system stop). Tap Resume to continue the remaining time or Finish to record your elapsed progress.",
                onlyIfTargetVisible = true,
            ),
            TourStep(
                id = "h_status",
                targetId = "home_protection_pill",
                title = "Live Protection Status",
                description = "Shows at a glance whether FocusLock's app-blocking permissions are Protected, Limited, or Off. Tap this badge anytime to open Protection settings and fix missing layers.",
            ),
            TourStep(
                id = "h_dial",
                targetId = "home_dial",
                title = "Focus Duration Dial",
                description = "Drag your finger along the circular ring to adjust between 5 and 120 minutes with subtle haptics. You can also tap the center timer readout to enter any custom duration up to 3 days (72h).",
            ),
            TourStep(
                id = "h_presets",
                targetId = "home_presets",
                title = "Quick Presets & Tick Ruler",
                description = "Tap 15m, 30m, 45m, or 60m for instant selection, tap Custom for longer blocks, or scroll the horizontal tick ruler for precise 5-minute adjustments.",
            ),
            TourStep(
                id = "h_start",
                targetId = "home_start",
                title = "Start Focus Session",
                description = "Locks all distracting apps until the timer completes and keeps only Essential apps, calls, keyboard, clock, and calculator accessible. Sessions over 2 hours ask for confirmation first.",
            ),
            TourStep(
                id = "h_progress",
                targetId = "home_today_progress",
                title = "Today's Progress & Streak",
                description = "Shows how close you are to your daily focus goal and displays your current consecutive qualifying-day streak. Only completed or ended sessions count toward today's total.",
            ),
            TourStep(
                id = "h_essentials",
                targetId = "home_essentials",
                title = "Essential Apps",
                description = "Displays the apps allowed to stay open during your next manual session. Tap here before starting to add or remove apps — new additions are locked once a session starts.",
            ),
        ),
    )
}
