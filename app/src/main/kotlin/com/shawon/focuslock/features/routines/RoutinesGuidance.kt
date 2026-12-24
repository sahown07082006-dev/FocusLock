package com.shawon.focuslock.features.routines

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

object RoutinesGuidance {

    val routinesDefinition = TourDefinition(
        tourId = TourId.ROUTINES,
        learnInfo = ScreenLearnInfo(
            title = "Scheduled Routines",
            purpose = "Automatically launch focus sessions on chosen weekdays and times without needing to start them manually.",
            keyPoints = listOf(
                "Tap + to create a routine with its own start time, duration, repeat weekdays, and optional Essential apps.",
                "Grant Exact alarms so Android does not delay scheduled routines when the phone is in Doze mode.",
                "If a routine is locked with Routine Lock, it stays ON and cannot be disabled, edited, or deleted until the lock timer expires. Missed-routine reboot behavior can be changed in Settings → Routines.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "r_alarm",
                targetId = "routines_exact_alarm_banner",
                title = "Exact Alarms Permission",
                description = "Exact alarms are currently off, so Android may delay scheduled routines when your screen is off. Tap Allow to open system alarm settings for accurate start times.",
                onlyIfTargetVisible = true,
            ),
            TourStep(
                id = "r_add",
                targetId = "routines_add_btn",
                title = "Create a New Routine",
                description = "Tap + to open the Routine Editor, where you set the schedule, duration, repeat days, per-routine allowed apps, and an optional multi-day commitment lock.",
            ),
            TourStep(
                id = "r_list",
                targetId = "routines_list",
                title = "Routine Cards & Controls",
                description = "Each card shows start time, duration, repeat days, and next trigger time. Use the switch to enable or disable unlocked routines, or tap any card to edit or inspect its lock.",
            ),
        ),
    )

    val editorDefinition = TourDefinition(
        tourId = TourId.ROUTINE_EDITOR,
        learnInfo = ScreenLearnInfo(
            title = "Routine Editor",
            purpose = "Configure when a repeating focus routine triggers, which apps stay allowed, and whether the routine is locked against changes.",
            keyPoints = listOf(
                "The top pill previews the exact start and end time window for your routine.",
                "FocusLock automatically checks all enabled routines and warns you if two schedules overlap on the same weekday.",
                "Locking a routine forces it ON for 6 hours to 15 days; while locked, you can only extend the lock duration, never disable or delete it.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "re_name",
                targetId = "routine_name_field",
                title = "Routine Name",
                description = "Give this focus block a clear name such as Morning Study or Sleep Lock so you can recognize it easily on the Routines list.",
            ),
            TourStep(
                id = "re_schedule",
                targetId = "routine_schedule_card",
                title = "Start Time, Duration & Repeat Days",
                description = "Adjust start hour/minute, duration (5m to 12h), and active weekdays. Once a routine is locked, these schedule controls become read-only until the lock ends.",
            ),
            TourStep(
                id = "re_apps",
                targetId = "routine_apps_card",
                title = "Routine Essential Apps",
                description = "Keep this on Default to use your Home Essential apps, or pick a dedicated allowlist that applies only when this specific routine triggers.",
            ),
            TourStep(
                id = "re_lock",
                targetId = "routine_lock_card",
                title = "Routine Commitment Lock",
                description = "Tap 6h–15d to lock this routine ON so it cannot be turned off, edited, or deleted until the lock finishes. While locked, you can only extend the lock further.",
            ),
        ),
    )
}
