package com.shawon.focuslock.features.onboarding

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

object OnboardingGuidance {

    val introDefinition = TourDefinition(
        tourId = TourId.INTRO,
        learnInfo = ScreenLearnInfo(
            title = "Welcome to FocusLock",
            purpose = "A quick 6-step overview of how FocusLock structures focus sessions, schedules, insights, and commitment locks.",
            keyPoints = listOf(
                "All detection and session tracking stays 100% local on your phone.",
                "You can replay this welcome guide anytime from any Help (?) menu or Settings → About.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "intro_welcome",
                targetId = "intro",
                title = "Welcome to FocusLock",
                description = "FocusLock helps you reclaim attention with timed focus blocks, repeating routines, and local app blocking — completely offline, with no account or internet tracking.",
            ),
            TourStep(
                id = "intro_home",
                targetId = "intro",
                title = "Starting a Focus Session",
                description = "On Home, drag the circular dial, tap a preset, or slide the tick ruler to pick 5m–120m (or tap the timer for up to 72h), then tap Start Focus.",
            ),
            TourStep(
                id = "intro_essentials",
                targetId = "intro",
                title = "Essential Apps Stay Open",
                description = "Only apps you choose under Essential apps stay usable while a session runs — plus calls, keyboard, clock, and calculator. Pick them before starting, as additions lock during sessions.",
            ),
            TourStep(
                id = "intro_routines",
                targetId = "intro",
                title = "Routines & Routine Locks",
                description = "Use the Routines tab to schedule automatic focus sessions on chosen weekdays. You can also lock any routine for 6h–15d so it cannot be turned off or deleted early.",
            ),
            TourStep(
                id = "intro_insights",
                targetId = "intro",
                title = "Insights & Focus Tower",
                description = "Review 7-day and 14-day focus bars on Insights, and watch your streak and Focus Tower grow on Progress as you complete daily qualifying sessions.",
            ),
            TourStep(
                id = "intro_settings",
                targetId = "intro",
                title = "Strict Mode, Uninstall Lock & Help",
                description = "Visit Settings → Protection & Strict Mode to configure tamper guards and Uninstall Lock. Tap ? on any screen for a guided tour, or (ⓘ) beside any setting for exact details.",
            ),
        ),
    )

    val goalDefinition = TourDefinition(
        tourId = TourId.ONBOARDING_GOAL,
        learnInfo = ScreenLearnInfo(
            title = "Primary Focus Goal",
            purpose = "Sets a comfortable starting session duration based on how you plan to use FocusLock.",
            keyPoints = listOf(
                "Selecting a goal only sets your initial default duration — you can pick any duration from 1 minute to 72 hours on Home later.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "og_list",
                targetId = "onboard_goal_list",
                title = "Choose Your Starting Goal",
                description = "Pick Study, Work, Reading, Sleep, Personal time, or Custom to pre-set your suggested timer length. You can change your default anytime in Settings → Focus.",
            ),
        ),
    )

    val essentialsDefinition = TourDefinition(
        tourId = TourId.ONBOARDING_ESSENTIALS,
        learnInfo = ScreenLearnInfo(
            title = "Essential Apps Setup",
            purpose = "Choose apps that you still need during focus blocks before your first session begins.",
            keyPoints = listOf(
                "Phone calls, default dialer, keyboard, clock/alarms, calculator, and file picker are always allowed automatically.",
                "If you skip choosing apps now, you can pick them later from Home or Settings → Focus.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "oe_card",
                targetId = "onboard_essentials_card",
                title = "Pick Essential Apps",
                description = "Tap Choose apps to whitelist tools like Notes, messaging, or study apps. Anything left unselected will be redirected back to FocusLock during active sessions.",
            ),
        ),
    )

    val howItWorksDefinition = TourDefinition(
        tourId = TourId.ONBOARDING_HOW_IT_WORKS,
        learnInfo = ScreenLearnInfo(
            title = "How Protection Works",
            purpose = "Explains FocusLock's privacy-first blocking model, Parachute exits, and honest Android OS boundaries.",
            keyPoints = listOf(
                "FocusLock checks only the active app package name locally on your device.",
                "No standard app without Device Owner can permanently block hardware Safe Mode or ADB.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "oh_card",
                targetId = "onboard_how_card",
                title = "Privacy & Honest Limits",
                description = "Blocking happens locally without reading screen content. Parachute tokens give controlled emergency exits unless locked by Strict Mode, and standard OS limits are clearly respected.",
            ),
        ),
    )

    val permissionsDefinition = TourDefinition(
        tourId = TourId.ONBOARDING_PERMISSIONS,
        learnInfo = ScreenLearnInfo(
            title = "Permission Setup",
            purpose = "Understand why each Android permission is requested and what works with or without it before opening system Settings.",
            keyPoints = listOf(
                "Tap (ⓘ) on any permission card for a full breakdown of ON/OFF behavior and OEM notes.",
                "On Android 13+ sideloaded APKs, open App Info → ⋮ menu → Allow restricted settings if Accessibility appears grayed out.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "op_acc",
                targetId = "perm_accessibility",
                title = "Accessibility Service (Primary Guard)",
                description = "Detects foreground app packages instantly so blocked apps cannot stay open, and enables Settings/Uninstall tamper protection. Tap (ⓘ) on the card to read full details before enabling.",
            ),
            TourStep(
                id = "op_notif",
                targetId = "perm_notifications",
                title = "Notifications",
                description = "Allows FocusLock to display your running countdown notification, session completion alerts, and protection-paused warnings.",
            ),
            TourStep(
                id = "op_rest",
                targetId = "perm_optional_group",
                title = "Optional Protection Layers",
                description = "Display over apps adds an instant native overlay, Usage Access provides a 1-second backup detector, and Exact Alarms keeps scheduled routines accurate in Doze.",
            ),
        ),
    )

    val readyDefinition = TourDefinition(
        tourId = TourId.ONBOARDING_READY,
        learnInfo = ScreenLearnInfo(
            title = "Ready to Focus",
            purpose = "Review your protection readiness, selected Essential apps, and starting duration before entering FocusLock.",
            keyPoints = listOf(
                "Start first session begins your timer immediately, while Explore FocusLock opens Home so you can set up routines or Strict Mode first.",
            ),
        ),
        steps = listOf(
            TourStep(
                id = "or_summary",
                targetId = "onboard_ready_summary",
                title = "Setup Summary",
                description = "Shows your current permission readiness, Essential app count, and starting session duration. You can adjust any of these anytime from Home or Settings.",
            ),
        ),
    )
}
