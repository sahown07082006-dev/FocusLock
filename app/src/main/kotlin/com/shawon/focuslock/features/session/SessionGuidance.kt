package com.shawon.focuslock.features.session

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

object SessionGuidance {

    val activeSessionDefinition = TourDefinition(
        tourId = TourId.ACTIVE_SESSION,
        learnInfo = ScreenLearnInfo(
            title = "Active Focus Session",
            purpose = "Enforces app blocking in the background while tracking your remaining session time accurately across screen-off and device restarts.",
            keyPoints = listOf(
                "Press your phone's Home button or swipe Home to open your allowed Essential apps; opening any other app redirects you back to FocusLock.",
                "Phone calls, default dialer, keyboard, clock/alarms, calculator, and file picker stay accessible automatically.",
                "If Strict Mode is enabled, Emergency Exit is locked until the countdown ends. Without Strict Mode, you can spend a Parachute token after the breathing pause.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "a_status",
                targetId = "session_status_pill",
                title = "Session Mode & Health",
                description = "Indicates whether Strict Mode or standard protection is active for this session. Tap it to view live Accessibility, Overlay, and Settings-guard status without interrupting your timer.",
            ),
            TourStep(
                id = "a_torch",
                targetId = "session_torch_pill",
                title = "Built-in Torch Toggle",
                description = "Quickly turn your phone's flashlight on or off right from the session screen without needing to open Quick Settings or pull down the notification shade.",
                onlyIfTargetVisible = true,
            ),
            TourStep(
                id = "a_timer",
                targetId = "session_timer_ring",
                title = "Countdown & App Blocking",
                description = "Shows exact remaining time and finish hour. Press Home anytime to open your chosen Essential apps — any blocked app you try to open will automatically send you back here.",
            ),
            TourStep(
                id = "a_actions",
                targetId = "session_actions",
                title = "Extend or Emergency Exit",
                description = "Use Extend to add extra focus minutes if you still have daily extensions left. In Strict Mode, early exit stays locked; otherwise Emergency Exit spends 1 Parachute token after a breathing pause.",
            ),
        ),
    )
}
