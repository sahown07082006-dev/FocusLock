package com.shawon.focuslock.features.settings

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

object SettingsGuidance {

    val mainDefinition = TourDefinition(
        tourId = TourId.SETTINGS,
        learnInfo = ScreenLearnInfo(
            title = "Settings Hub",
            purpose = "Central hub for Android permissions, Uninstall Lock, Strict Mode guards, session defaults, theme, local backups, and update checks.",
            keyPoints = listOf(
                "Tap any category to open its dedicated page — each subpage also has its own Help (?) tour and (ⓘ) info buttons.",
                "When Uninstall Lock, a locked routine, or a Strict Mode session is active, Strict guards become one-way (stricter only).",
            ),
        ),
        steps = listOf(
            TourStep("s_prot", "settings_row_PROTECTION", "Protection & Permissions", "Inspect live permission health, configure the standalone timed Uninstall Lock (1h–15d), enable Device Admin, and read OEM battery setup steps."),
            TourStep("s_strict", "settings_row_STRICT_MODE", "Strict Mode Guards", "Lock emergency exits during sessions and enable Settings, notification shade, power-menu, and fallback protection controls."),
            TourStep("s_focus", "settings_row_FOCUS", "Focus Defaults", "Choose your default Essential apps, starting session length, daily focus goal, and daily extension limit."),
            TourStep("s_routines", "settings_row_ROUTINES", "Routine Reboot Policy", "Control whether missed routines after a device reboot are skipped or automatically started for their remaining window."),
            TourStep("s_app", "settings_row_APPEARANCE", "Appearance & Motion", "Switch between Dark, Light, and System themes, and toggle dial haptics or smooth motion transitions."),
            TourStep("s_priv", "settings_row_PRIVACY_DATA", "Privacy, Backups & Reset", "Export or restore preferences and routines via local JSON clipboard backups, replay onboarding, or wipe local data."),
            TourStep("s_about", "settings_row_ABOUT", "About & Check for Updates", "View version details, verify FocusLock's 100% offline status, check GitHub Releases in your browser, or replay the welcome tour."),
        ),
    )

    val protectionDefinition = TourDefinition(
        tourId = TourId.SETTINGS_PROTECTION,
        learnInfo = ScreenLearnInfo(
            title = "Protection Settings",
            purpose = "Monitors every permission layer FocusLock relies on and manages standalone Uninstall Lock.",
            keyPoints = listOf(
                "Tap (ⓘ) next to Uninstall lock or any permission to understand exact ON/OFF behavior and OEM limits before changing it.",
                "Uninstall Lock works even between sessions and cannot be shortened or cancelled early — only extended.",
                "Enabling both Accessibility and Device Admin gives the strongest local protection against impulsive uninstalls.",
            ),
        ),
        steps = listOf(
            TourStep("sp_health", "prot_health_card", "Protection Health & Refresh", "Shows overall protection status across Accessibility, Overlay, Usage Access, Notifications, and services. Tap Refresh status after changing Android system settings."),
            TourStep("sp_uninstall", "prot_uninstall_lock", "Timed Uninstall Lock", "Tap 1h–15d to block access to FocusLock's App Info, Accessibility toggle, Device Admin deactivation, and launcher uninstall dialogs. Once active, an instant 0ms overlay absorbs touches, returns Home, and locks your screen."),
            TourStep("sp_perms", "prot_permissions_list", "Android Permissions & Device Admin", "Tap any permission row to enable it in Android settings, or tap (ⓘ) to learn what works with or without it. On Android 13+ sideloaded APKs, allow restricted settings in App Info first."),
            TourStep("sp_battery", "prot_battery_guide", "OEM Battery Reliability Guide", "Opens manufacturer-specific instructions (Xiaomi, Samsung, Oppo, Vivo, etc.) so aggressive battery savers do not kill FocusLock or disconnect Accessibility overnight."),
        ),
    )

    val strictModeDefinition = TourDefinition(
        tourId = TourId.SETTINGS_STRICT_MODE,
        learnInfo = ScreenLearnInfo(
            title = "Strict Mode",
            purpose = "Hardens active focus sessions by locking early exits and guarding Settings, system drawers, and power menus.",
            keyPoints = listOf(
                "Tap (ⓘ) next to any toggle for exact dependencies — some guards require Accessibility, Device Admin, or Lock emergency exit to be ON.",
                "Accessibility-only mode hides the foreground notification, NOT stronger detection (Usage Access fallback cannot run without the foreground service).",
                "When Uninstall Lock, a locked routine, or a Strict session is active, enabled guards lock in one-way mode (can only be strengthened).",
            ),
        ),
        steps = listOf(
            TourStep("ss_banner", "strict_lock_banner", "One-Way Lock Active", "A Strict session, locked routine, or Uninstall Lock is currently active. Enabled guards and exit pause cannot be lowered until the commitment expires.", onlyIfTargetVisible = true),
            TourStep("ss_exit", "strict_row_exit_and_settings", "Exit Lock & Settings Guard", "Lock emergency exit disables Parachute exits during active sessions. Settings & uninstall guard protects FocusLock's tamper screens (or all of Settings when both toggles are ON)."),
            TourStep("ss_shade", "strict_row_shade_and_power", "Shade & Power-Menu Guards", "Automatically dismisses the notification shade when unlocked and counters power menus during Strict sessions. Enable Lock screen on power menu (requires Device Admin) to lock the phone immediately on power-menu attempts."),
            TourStep("ss_stealth", "strict_row_stealth_and_fallback", "Accessibility-Only vs Usage Fallback", "Accessibility-only mode hides the persistent session notification (and 'Active apps' stop button), while Usage Access fallback polls every 1s if Accessibility stops. Note that Usage fallback only works when Accessibility-only mode is OFF."),
            TourStep("ss_cool", "strict_row_cooldown", "Exit Breathing Pause", "Sets how many seconds (0s–60s) of breathing pause are required before an Emergency Exit confirms when Strict Mode is off."),
        ),
    )

    val focusDefinition = TourDefinition(
        tourId = TourId.SETTINGS_FOCUS,
        learnInfo = ScreenLearnInfo(
            title = "Focus Defaults",
            purpose = "Customize your default Essential apps allowlist, starting duration, daily goal, and extension allowance.",
            keyPoints = listOf(
                "Changes apply immediately on Home and Insights/Progress.",
                "Adding new Essential apps or raising daily extensions is locked while a session or locked routine is active.",
            ),
        ),
        steps = listOf(
            TourStep("sf_ess", "focus_row_essentials", "Default Essential Apps", "Pick apps that stay accessible during manual focus sessions and default routines. Adding new apps locks automatically while a session or locked routine runs."),
            TourStep("sf_def", "focus_row_defaults", "Default Duration & Daily Goal", "Set the starting timer length pre-selected on Home (5m–180m) and the daily focused-minutes target used across Progress rings and charts."),
            TourStep("sf_ext", "focus_row_extensions", "Daily Extensions Limit", "Controls how many +5m extensions you may use per day during active sessions. Set to 0 to hide the Extend button completely."),
        ),
    )

    val routinesDefinition = TourDefinition(
        tourId = TourId.SETTINGS_ROUTINES,
        learnInfo = ScreenLearnInfo(
            title = "Routine Reboot Behavior",
            purpose = "Choose how FocusLock handles a scheduled routine whose start time passed while the phone was powered off.",
            keyPoints = listOf(
                "Only applies if your phone boots back up while the routine's scheduled time window is still active and no other session is running.",
            ),
        ),
        steps = listOf(
            TourStep("sr_missed", "routines_pref_missed", "Missed Routine Policy", "Choose 'Skip missed routine' to wait for the next scheduled day, or 'Start remaining window after reboot' to automatically begin the rest of that routine if the phone restarts mid-window."),
        ),
    )

    val appearanceDefinition = TourDefinition(
        tourId = TourId.SETTINGS_APPEARANCE,
        learnInfo = ScreenLearnInfo(
            title = "Appearance & Motion",
            purpose = "Personalize FocusLock's visual theme, dial haptics, and animation behavior.",
            keyPoints = listOf(
                "Turning off Smooth animations switches screens and progress indicators instantly and disables spotlight/breathing animations.",
            ),
        ),
        steps = listOf(
            TourStep("sa_lang", "appearance_language_group", "App Language", "Follow your phone's system language or switch directly between English and বাংলা. Timer digits always stay in crisp 0-9 format."),
            TourStep("sa_theme", "appearance_theme_group", "Color Theme", "Switch between Dark, Light, or System-matched appearance across all screens and blocking overlays."),
            TourStep("sa_motion", "appearance_motion_group", "Haptics & Smooth Animations", "Enable subtle tactile clicks on the timer dial and tick ruler, or turn off animations for instant transitions."),
        ),
    )

    val privacyDefinition = TourDefinition(
        tourId = TourId.SETTINGS_PRIVACY_DATA,
        learnInfo = ScreenLearnInfo(
            title = "Privacy & Local Data",
            purpose = "Back up or restore your configuration locally as JSON text without cloud accounts, or reset local data.",
            keyPoints = listOf(
                "FocusLock never creates accounts, shows ads, or uploads data off your device.",
                "Restoring a backup cannot weaken active Strict locks, locked routines, or Uninstall Lock.",
            ),
        ),
        steps = listOf(
            TourStep("spd_backup", "privacy_backup_card", "Local JSON Backups & Onboarding", "Copy your preferences and routines as JSON text before switching APK signatures or devices, restore saved JSON anytime, or reopen the initial onboarding setup."),
            TourStep("spd_delete", "privacy_delete_btn", "Delete All Local Data", "Clears all history, routines, Essential apps, and preferences. Automatically locked while Uninstall Lock, a locked routine, or an active session is running."),
        ),
    )

    val aboutDefinition = TourDefinition(
        tourId = TourId.SETTINGS_ABOUT,
        learnInfo = ScreenLearnInfo(
            title = "About & Updates",
            purpose = "Verify FocusLock's offline-only privacy model, check GitHub Releases for newer signed APKs, or replay the welcome tour.",
            keyPoints = listOf(
                "FocusLock requests NO INTERNET permission — tapping Check for updates opens your browser so you stay in full control.",
            ),
        ),
        steps = listOf(
            TourStep("sab_info", "about_info_card", "Version & Offline Guarantee", "Displays current version, package ID, and confirmation that FocusLock operates 100% offline with zero internet permission."),
            TourStep("sab_actions", "about_actions_card", "Check Updates & Welcome Tour", "Check for updates opens your GitHub Releases page in the browser so you can install signed updates in place. Replay welcome tour re-runs the 6-step overview anytime."),
        ),
    )

    val allDefinitions: List<TourDefinition> = listOf(
        mainDefinition,
        protectionDefinition,
        strictModeDefinition,
        focusDefinition,
        routinesDefinition,
        appearanceDefinition,
        privacyDefinition,
        aboutDefinition,
    )
}
