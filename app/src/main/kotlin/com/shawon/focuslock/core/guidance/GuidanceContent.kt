package com.shawon.focuslock.core.guidance

object GuidanceContent {

    val introSteps: List<TourStep> = listOf(
        TourStep(
            id = "intro_welcome",
            targetId = "intro",
            title = "Welcome to FocusLock",
            description = "FocusLock keeps you on track with timed focus sessions, scheduled routines, and local app blocking — completely offline and private.",
        ),
        TourStep(
            id = "intro_home",
            targetId = "intro",
            title = "Home & Starting Sessions",
            description = "Spin the timer dial, tap a preset, or slide the tick ruler on Home, then tap Start Focus whenever you are ready.",
        ),
        TourStep(
            id = "intro_essentials",
            targetId = "intro",
            title = "Essential Apps",
            description = "Only your chosen Essential apps stay open during a session, along with calls, clock, calculator, and keyboard.",
        ),
        TourStep(
            id = "intro_routines",
            targetId = "intro",
            title = "Routines & Schedules",
            description = "Create recurring routines on the Routines tab to start focus sessions automatically on chosen days and times.",
        ),
        TourStep(
            id = "intro_insights",
            targetId = "intro",
            title = "Insights & Progress",
            description = "Track your 7-day and 14-day focus trends, daily goals, streaks, and Focus Tower floors as you finish sessions.",
        ),
        TourStep(
            id = "intro_settings",
            targetId = "intro",
            title = "Settings & Protection",
            description = "Configure Strict Mode, Uninstall Lock, permissions, and local backups in Settings. Tap ? anytime for screen help.",
        ),
    )

    fun screenLearnInfo(tourId: TourId): ScreenLearnInfo = when (tourId) {
        TourId.INTRO -> ScreenLearnInfo(
            title = "About FocusLock",
            purpose = "Offline-first focus timer and app blocker.",
            keyPoints = listOf(
                "Pick your allowed Essential apps before starting a session.",
                "Use Strict Mode or Routine/Uninstall locks when you want stronger commitment.",
                "Tap (ⓘ) next to any setting or permission for exact ON/OFF behavior.",
            ),
        )
        TourId.HOME -> ScreenLearnInfo(
            title = "Home Screen",
            purpose = "Start timed focus sessions and check today's progress at a glance.",
            keyPoints = listOf(
                "Drag the ring, tap presets, or scroll the tick ruler to pick 5m–120m (or tap the dial for up to 72h).",
                "Essential apps chosen here remain usable during manual focus sessions.",
                "The top pill reflects live Accessibility, Overlay, and Usage Access readiness.",
            ),
        )
        TourId.ACTIVE_SESSION -> ScreenLearnInfo(
            title = "Active Session",
            purpose = "Tracks your running focus countdown and enforces app blocking.",
            keyPoints = listOf(
                "Press Home to open your allowed Essential apps; non-allowed apps redirect to the block screen.",
                "Use Extend (if daily limit remains) or Emergency exit (if Strict Mode is off).",
                "Tap the top status pill to inspect live protection health without stopping your timer.",
            ),
        )
        TourId.ROUTINES -> ScreenLearnInfo(
            title = "Routines",
            purpose = "Automatically start focus sessions on a repeating weekly schedule.",
            keyPoints = listOf(
                "Tap + to create a routine with its own time, duration, repeat days, and allowed apps.",
                "Enable Exact alarms if prompted so routines start on time during Doze.",
                "Locked routines stay enabled and cannot be edited or deleted until their lock expires.",
            ),
        )
        TourId.ROUTINE_EDITOR -> ScreenLearnInfo(
            title = "Routine Editor",
            purpose = "Configure schedule timing, allowed apps, and optional commitment lock.",
            keyPoints = listOf(
                "Leaving Essential apps on Default uses your Home Essential apps list.",
                "Lock routine prevents turning off, editing, or deleting the routine until the lock ends.",
                "FocusLock warns you automatically if two enabled routines overlap.",
            ),
        )
        TourId.APP_PICKER -> ScreenLearnInfo(
            title = "Essential Apps Picker",
            purpose = "Choose which apps remain accessible while a focus session is active.",
            keyPoints = listOf(
                "Phone calls, default dialer, keyboard, clock, and calculator are always exempt.",
                "Use search and category chips to find apps quickly.",
                "Adding new apps is locked while a session or locked routine is active.",
            ),
        )
        TourId.INSIGHTS -> ScreenLearnInfo(
            title = "Insights",
            purpose = "Review your focused time trends and recent completed or ended sessions.",
            keyPoints = listOf(
                "Switch between 7 Days and 14 Days and tap any bar to inspect that day.",
                "Only finished sessions (Done, Parachute, Ended, Interrupted) count toward totals.",
            ),
        )
        TourId.PROGRESS -> ScreenLearnInfo(
            title = "Progress",
            purpose = "Track streaks, daily goals, parachute tokens, and your Focus Tower.",
            keyPoints = listOf(
                "A day qualifies for streaks and Focus Tower floors once you complete at least 1 session meeting the daily threshold.",
                "Tap any floor block in Focus Tower to see which day earned it.",
                "Parachute tokens refill by 1 each new day up to your maximum.",
            ),
        )
        TourId.SETTINGS -> ScreenLearnInfo(
            title = "Settings",
            purpose = "Manage permissions, Strict Mode, session defaults, appearance, and backups.",
            keyPoints = listOf(
                "Tap any (ⓘ) icon inside a subpage to see exact ON/OFF effects and device limitations.",
                "While Strict Mode, Uninstall Lock, or a locked routine is active, guards become one-way (stricter only).",
            ),
        )
        TourId.ONBOARDING_PERMISSIONS -> ScreenLearnInfo(
            title = "Permission Setup",
            purpose = "Understand why each Android permission is requested before opening system settings.",
            keyPoints = listOf(
                "Tap (ⓘ) on any permission card to view requirements and limitations first.",
                "You can skip optional permissions and change them anytime in Settings → Protection.",
            ),
        )
    }

    fun tourSteps(tourId: TourId): List<TourStep> = when (tourId) {
        TourId.INTRO -> introSteps
        TourId.HOME -> listOf(
            TourStep("h_status", "home_protection_pill", "Protection Status", "Shows whether Accessibility, Overlay, and Usage Access are active. Tap to open Protection settings."),
            TourStep("h_dial", "home_dial", "Focus Duration Dial", "Drag around the ring to set 5m–120m, or tap the center to enter any custom duration up to 72 hours."),
            TourStep("h_presets", "home_presets", "Presets & Tick Ruler", "Pick quick presets or scroll the tick ruler below for fine 5-minute adjustments."),
            TourStep("h_start", "home_start", "Start Focus", "Begins your focus session immediately and locks non-essential apps until the timer completes."),
            TourStep("h_progress", "home_today_progress", "Today's Progress & Streak", "Tracks your focused minutes against your daily goal alongside your current qualifying day streak."),
            TourStep("h_essentials", "home_essentials", "Essential Apps", "Tap here before starting to choose which apps remain usable during your session."),
        )
        TourId.ACTIVE_SESSION -> listOf(
            TourStep("a_status", "session_status_pill", "Session Protection Status", "Shows whether Strict Mode and background guards are live. Tap to inspect health details."),
            TourStep("a_timer", "session_timer_ring", "Remaining Time", "Live countdown until your session ends. Press Home anytime to use your chosen Essential apps."),
            TourStep("a_actions", "session_actions", "Extensions & Exit Controls", "Extend adds extra focus minutes if daily limit allows. In Strict Mode, emergency exits stay locked."),
        )
        TourId.ROUTINES -> listOf(
            TourStep("r_add", "routines_add_btn", "Create a Routine", "Tap + to schedule a repeating focus session with custom times and allowed apps."),
            TourStep("r_list", "routines_list", "Routine Cards", "Toggle routines on/off, tap a card to edit or add a Routine Lock, or review next trigger times."),
        )
        TourId.ROUTINE_EDITOR -> listOf(
            TourStep("re_name", "routine_name_field", "Routine Name", "Give this scheduled focus block a clear name. Locked routines cannot be renamed until unlocked."),
            TourStep("re_schedule", "routine_schedule_card", "Time, Duration & Repeat", "Adjust start time, session length, and active weekdays for this routine."),
            TourStep("re_apps", "routine_apps_card", "Routine Essential Apps", "Use your default Essential apps or pick a dedicated allowlist just for this routine."),
            TourStep("re_lock", "routine_lock_card", "Lock Routine", "Optionally lock this routine for 6h–15d so it cannot be turned off, edited, or deleted early."),
        )
        TourId.APP_PICKER -> listOf(
            TourStep("ap_search", "picker_search", "Find Apps Fast", "Search by app name or package, or filter by category chips below."),
            TourStep("ap_list", "picker_list", "Allowed During Focus", "Checked apps stay usable during sessions. Calls, keyboard, clock, and calculator are always exempt."),
            TourStep("ap_done", "picker_done_bar", "Save Selection", "Review your selected count and tap Done to save. Adding new apps is disabled during active locks."),
        )
        TourId.INSIGHTS -> listOf(
            TourStep("i_range", "insights_range", "Time Range", "Switch between 7-day and 14-day views to inspect short-term or two-week consistency."),
            TourStep("i_chart", "insights_chart", "Daily Focus Chart", "Green bars mark days that met your goal. Tap any bar to view that day's exact total."),
            TourStep("i_metrics", "insights_metrics", "Summary Totals", "Shows weekly time, all-time total, completed sessions, and average completed session length."),
            TourStep("i_recent", "insights_recent", "Recent Sessions", "Lists your latest finished sessions and whether each completed normally or ended early."),
        )
        TourId.PROGRESS -> listOf(
            TourStep("p_streak", "progress_streak", "Day Streak", "Consecutive days with at least one completed session meeting your daily qualifying minutes."),
            TourStep("p_goal", "progress_daily_goal", "Daily Goal & Best Day", "Shows today's progress toward your daily target and your highest-focus day on record."),
            TourStep("p_meta", "progress_longest_parachute", "Longest Streak & Parachutes", "Displays your all-time longest streak and remaining emergency Parachute exit tokens."),
            TourStep("p_tower", "progress_tower", "Focus Tower", "Adds a new floor for each qualifying focus day. Tap any floor block to see the day it represents."),
        )
        TourId.SETTINGS -> listOf(
            TourStep("s_prot", "settings_row_PROTECTION", "Protection & Permissions", "Check Accessibility, Overlay, Usage Access, Device Admin, and timed Uninstall Lock."),
            TourStep("s_strict", "settings_row_STRICT_MODE", "Strict Mode", "Lock emergency exits and configure Settings, notification shade, and power-menu guards."),
            TourStep("s_focus", "settings_row_FOCUS", "Focus Defaults", "Set Essential apps, default session duration, daily goal, and daily extension limits."),
            TourStep("s_routines", "settings_row_ROUTINES", "Routine Behavior", "Choose whether missed routines after a reboot are skipped or resumed for their remaining window."),
            TourStep("s_appearance", "settings_row_APPEARANCE", "Appearance & Data", "Adjust theme, haptics, animations, local JSON backups, or check for app updates in About."),
        )
        TourId.ONBOARDING_PERMISSIONS -> listOf(
            TourStep("op_acc", "perm_accessibility", "Accessibility Service", "Primary instant detector for foreground apps. Never reads screen text outside guard checks."),
            TourStep("op_notif", "perm_notifications", "Notifications", "Allows ongoing session countdowns, watchdog reminders, and completion alerts."),
            TourStep("op_rest", "perm_optional_group", "Optional Layers", "Overlay, Usage Access, and Exact Alarms improve visual blocking, backup detection, and routine accuracy."),
        )
    }

    private val explanations: Map<String, SettingExplanation> = listOf(
        // --- Strict Mode settings ---
        SettingExplanation(
            id = "strict_emergency_exit",
            title = "Lock emergency exit",
            whatItDoes = "Disables the Emergency Exit (Parachute) button during active focus sessions so you must finish the timer.",
            whenOn = "Parachute exit is locked while a session runs, and active Strict Mode guards cannot be turned off until the session ends.",
            whenOff = "You can end a session early by spending 1 Parachute token after waiting through the exit breathing pause.",
            requirements = "No extra Android permission required; enforced inside FocusLock.",
            limitations = "Only locks in-app early exit. On its own, it does not block Android Settings Force Stop unless Settings & uninstall guard is also enabled.",
        ),
        SettingExplanation(
            id = "strict_settings_guard",
            title = "Settings & uninstall guard",
            whatItDoes = "Guards Android Settings and package installer screens during active focus sessions.",
            whenOn = "If Lock emergency exit is also ON, opening any Settings/Installer app is blocked; otherwise only FocusLock's own App Info, Accessibility, and Device Admin screens are blocked.",
            whenOff = "Android Settings remains open during sessions unless a standalone Uninstall Lock is active.",
            requirements = "Accessibility Service must be enabled and live. Display over apps adds an instant overlay.",
            limitations = "Cannot permanently prevent hardware Safe Mode reboots or ADB removal on standard consumer devices.",
        ),
        SettingExplanation(
            id = "strict_shade_guard",
            title = "Notification shade guard",
            whatItDoes = "Automatically closes the notification shade / Quick Settings panel if pulled down while the phone is unlocked during a Strict session.",
            whenOn = "Pulling down the notification drawer during an unlocked Strict Mode session triggers dismiss/back immediately.",
            whenOff = "Notifications and Quick Settings can be pulled down normally during focus sessions.",
            requirements = "Accessibility Service (live) and Lock emergency exit must both be enabled.",
            limitations = "Intentionally inactive on the lock screen. Some OEM quick panels may briefly appear before Android completes the dismiss action.",
        ),
        SettingExplanation(
            id = "strict_power_back",
            title = "Power-menu back guard",
            whatItDoes = "Watches for system power/restart menu windows during a Strict Mode session and attempts to dismiss them.",
            whenOn = "Presses Back (or locks screen if Lock screen on power menu is also enabled) when a power-menu window appears.",
            whenOff = "The Android power/restart menu opens normally.",
            requirements = "Accessibility Service (live) and Lock emergency exit must both be enabled.",
            limitations = "Power-menu window names vary across manufacturers, and hardware long-press power reboots (10–15 seconds) cannot be blocked by any standard app.",
        ),
        SettingExplanation(
            id = "strict_power_lock",
            title = "Lock screen on power menu",
            whatItDoes = "Immediately locks the phone screen whenever Power-menu back guard detects the power menu during a Strict Mode session.",
            whenOn = "Calls Device Admin lockNow() while the screen is awake instead of only sending a Back action.",
            whenOff = "Power-menu guard only attempts to close the menu using Back.",
            requirements = "Device Admin must be active, Accessibility Service live, Lock emergency exit ON, and Power-menu back guard ON.",
            limitations = "Requires a device PIN/pattern/password to create real friction, and still cannot stop hardware force-restart.",
        ),
        SettingExplanation(
            id = "strict_stealth_mode",
            title = "Accessibility-only mode",
            whatItDoes = "Skips running FocusLock's persistent foreground-service notification while Accessibility Service is live.",
            whenOn = "Hides the persistent session notification so Android's 'Active apps' drawer does not show a quick Stop button for FocusLock.",
            whenOff = "Runs FocusForegroundService with an ongoing countdown notification, keeping Usage Access fallback and active keep-alive running.",
            requirements = "Accessibility Service must remain enabled and connected.",
            limitations = "This is NOT stronger protection: without the foreground service, Usage Access fallback cannot run if Accessibility disconnects, and aggressive OEM battery savers may pause background checks unless Battery is set to Unrestricted.",
        ),
        SettingExplanation(
            id = "strict_usage_fallback",
            title = "Usage Access fallback",
            whatItDoes = "Acts as a backup foreground-app detector if Accessibility Service disconnects while a foreground-service session is active.",
            whenOn = "Polls UsageStats events roughly once per second while the screen is awake whenever Accessibility is off and FocusForegroundService is running.",
            whenOff = "Only Accessibility Service detects foreground apps; if it disconnects, blocking pauses until re-enabled.",
            requirements = "Usage Access permission granted and Accessibility-only mode must be OFF.",
            limitations = "Backup detection only — it is slower (~1s polling) than instant Accessibility detection and cannot scan Settings tamper screens, dismiss the shade/power menu, or trigger Home ejection.",
        ),
        SettingExplanation(
            id = "strict_exit_cooldown",
            title = "Exit breathing pause",
            whatItDoes = "Sets how many seconds (0s–60s) you must pause and breathe before confirming an Emergency Exit.",
            whenOn = "Shows an inhale/exhale breathing timer inside the Emergency Exit dialog before the End session button unlocks.",
            whenOff = "Setting this to 0s allows immediate confirmation when spending a Parachute token.",
            requirements = "Applies when Lock emergency exit is OFF and Parachute tokens are available.",
            limitations = "While a Strict lock, locked routine, or Uninstall Lock is active, this pause can only be increased, not shortened.",
        ),
        // --- Uninstall Lock ---
        SettingExplanation(
            id = "uninstall_lock",
            title = "Uninstall lock",
            whatItDoes = "Protects FocusLock from being uninstalled or having Accessibility/Device Admin disabled for a chosen duration, even between sessions.",
            whenOn = "When FocusLock's App Info, Accessibility toggle, Device Admin deactivation, or launcher uninstall dialog opens, an instant 0ms overlay blocks touches, returns Home, and locks the screen.",
            whenOff = "FocusLock's App Info, Accessibility, and Device Admin screens can be opened normally outside Strict sessions.",
            requirements = "Accessibility Service (required to detect tamper screens). Device Admin (required for screen auto-lock).",
            limitations = "Cannot be shortened or cancelled early once enabled — only extended. Cannot prevent Safe Mode or ADB uninstall on non-Device-Owner phones.",
        ),
        // --- Permissions ---
        SettingExplanation(
            id = "perm_accessibility",
            title = "Accessibility service",
            whatItDoes = "Detects the current foreground app package locally so FocusLock can block distracting apps and guard tamper screens immediately.",
            whenOn = "Instant app blocking, Settings/Uninstall tamper protection, Home ejection, and optional shade/power-menu guards work.",
            whenOff = "FocusLock cannot block apps instantly; only timer tracking and slower Usage Access fallback (if granted) remain available.",
            requirements = "Enabled manually in Android Accessibility settings (Allow restricted settings in App Info first on Android 13+ sideloaded APKs).",
            limitations = "FocusLock never reads messages or personal text outside its targeted tamper-screen checks and never sends data off your device.",
        ),
        SettingExplanation(
            id = "perm_overlay",
            title = "Display over apps",
            whatItDoes = "Allows FocusLock to display a full-screen reminder overlay right away when a blocked app opens during an active session.",
            whenOn = "Shows an immediate native overlay while redirecting you back to FocusLock.",
            whenOff = "App blocking still works via Home redirection and BlockScreenActivity, though transitions may look slightly less seamless on some OEMs.",
            requirements = "Granted in Android 'Display over other apps' settings.",
            limitations = "Does not affect phone calls; FocusLock automatically hides overlays during incoming or active calls.",
        ),
        SettingExplanation(
            id = "perm_usage",
            title = "Usage Access",
            whatItDoes = "Provides backup foreground-app detection if Accessibility Service is turned off or killed by the system.",
            whenOn = "FocusForegroundService polls recent app-launch events every second while the screen is awake if Accessibility is disconnected.",
            whenOff = "No backup app detection exists if Accessibility stops.",
            requirements = "Granted in Android Usage Access settings; requires Usage Access fallback ON and Accessibility-only mode OFF.",
            limitations = "Backup only — up to 1 second slower than Accessibility and cannot block Settings tamper dialogs or dismiss system drawers.",
        ),
        SettingExplanation(
            id = "perm_notifications",
            title = "Notifications",
            whatItDoes = "Lets FocusLock display the ongoing session countdown, watchdog protection warnings, and completion alerts.",
            whenOn = "Shows live remaining time in your notification bar and alerts you if protection pauses.",
            whenOff = "Sessions still run, but countdown and protection-paused warnings cannot appear.",
            requirements = "Notification permission enabled (Android 13+).",
            limitations = "Android 13+ allows users to see active foreground services in the 'Active apps' drawer unless Accessibility-only mode is enabled.",
        ),
        SettingExplanation(
            id = "perm_exact_alarms",
            title = "Exact alarms",
            whatItDoes = "Allows scheduled Routines and session end alarms to fire accurately at the exact minute, even in Doze mode.",
            whenOn = "Routines start on time and sessions finish promptly when the screen is off.",
            whenOff = "Android may delay scheduled routines or background end checks by several minutes to batch battery wakeups.",
            requirements = "Alarms & reminders permission on Android 12+.",
            limitations = "Only affects scheduled timing; manual sessions started from Home always run reliably while awake.",
        ),
        SettingExplanation(
            id = "perm_device_admin",
            title = "Device Admin",
            whatItDoes = "Prevents one-tap uninstallation of FocusLock and grants lockNow() so the screen locks when tamper screens are detected.",
            whenOn = "Uninstall is blocked by Android until Device Admin is deactivated, and Uninstall Lock / Strict power-menu guard can lock the screen.",
            whenOff = "FocusLock can be uninstalled directly and tamper guards can only send you Home without locking the screen.",
            requirements = "Activated in Security / Device admin settings (on Android 13+ sideloads, allow restricted settings in App Info first).",
            limitations = "Only uses the standard force-lock policy (zero wipe/brick risk). Cannot stop Safe Mode or ADB commands.",
        ),
        // --- Focus, Routines, Appearance, Privacy, About ---
        SettingExplanation(
            id = "focus_essential_apps",
            title = "Essential apps",
            whatItDoes = "Defines the default list of apps that remain accessible during focus sessions.",
            whenOn = "Selected apps open normally during manual sessions and default routines.",
            whenOff = "If none are selected, only phone calls, dialer, keyboard, clock, calculator, and system files remain usable.",
            requirements = "None. Must be configured before a session or locked routine begins.",
            limitations = "Adding new apps is locked while any focus session or locked routine is active.",
        ),
        SettingExplanation(
            id = "focus_default_duration",
            title = "Default session",
            whatItDoes = "Sets the initial minutes pre-selected on the Home screen dial.",
            whenOn = "Home opens ready at this duration (5m–180m).",
            limitations = "You can still choose any duration from 1m to 4320m directly on Home before starting.",
        ),
        SettingExplanation(
            id = "focus_daily_goal",
            title = "Daily focus goal",
            whatItDoes = "Sets your daily focused-minutes target shown on Home and Progress.",
            whenOn = "Charts and progress rings measure today's focused minutes against this target.",
            limitations = "Changing the goal updates progress displays immediately; streaks also require at least 1 completed session meeting qualifying minutes.",
        ),
        SettingExplanation(
            id = "focus_daily_extensions",
            title = "Daily extensions",
            whatItDoes = "Controls how many times per day you can tap Extend (+5m) during active sessions.",
            whenOn = "Allows extending active sessions up to the chosen daily count (1–6).",
            whenOff = "Setting this to 0 hides the Extend button completely during sessions.",
            limitations = "Cannot be increased while any session or locked routine is active.",
        ),
        SettingExplanation(
            id = "routine_missed_policy",
            title = "Missed routine behavior",
            whatItDoes = "Determines what happens if the phone was turned off during a routine's start time and turns back on inside its window.",
            whenOn = "'Start remaining window after reboot' starts a session for the remaining minutes of that routine.",
            whenOff = "'Skip missed routine' ignores the missed window and waits for the next scheduled day.",
            requirements = "Boot receiver must complete after restart; Exact alarms recommended.",
            limitations = "Only triggers if no other session is already active.",
        ),
        SettingExplanation(
            id = "appearance_theme",
            title = "Theme",
            whatItDoes = "Switches FocusLock between Dark, Light, and System-matched appearance.",
            limitations = "System overlays during blocking automatically adapt to your chosen theme.",
        ),
        SettingExplanation(
            id = "appearance_haptics",
            title = "Haptic feedback",
            whatItDoes = "Adds subtle tactile clicks when rotating the Home timer dial, sliding the tick ruler, or tapping presets.",
            whenOn = "Triggers light system haptic ticks during dial interaction.",
            whenOff = "Dial and ruler interactions remain silent.",
            limitations = "Respects Android system touch-feedback settings.",
        ),
        SettingExplanation(
            id = "appearance_animations",
            title = "Smooth animations",
            whatItDoes = "Controls UI motion transitions, progress ring smoothing, and breathing/completion reveals.",
            whenOn = "Uses subtle, fast FocusMotion transitions.",
            whenOff = "Switches screens and progress indicators instantly to reduce motion.",
            limitations = "Automatically honors Android's system 'Remove animations' developer setting.",
        ),
        SettingExplanation(
            id = "privacy_backup_copy",
            title = "Copy backup JSON",
            whatItDoes = "Exports your local preferences and routines as plain JSON text to your clipboard.",
            limitations = "Session history totals are summarized; backups never leave your device unless you paste them elsewhere.",
        ),
        SettingExplanation(
            id = "privacy_backup_restore",
            title = "Restore backup JSON",
            whatItDoes = "Imports FocusLock preferences and routines from pasted JSON backup text.",
            limitations = "While a lock or active session is running, imported settings cannot weaken active Strict guards, locked routines, or Essential app restrictions.",
        ),
        SettingExplanation(
            id = "privacy_delete_data",
            title = "Delete all local data",
            whatItDoes = "Wipes local session history, routines, allowed apps, and preferences from this device.",
            limitations = "Disabled automatically while Uninstall Lock, a locked routine, or an active focus session is running.",
        ),
        SettingExplanation(
            id = "about_check_updates",
            title = "Check for updates",
            whatItDoes = "Opens the official release channel in your browser or Telegram so you can download newer signed APK updates.",
            requirements = "No INTERNET permission is added to FocusLock — your browser handles the check while FocusLock remains 100% offline.",
            limitations = "Always install updates signed with the same developer certificate so your settings and stats are preserved.",
        ),
    ).associateBy { it.id }

    fun getExplanation(id: String): SettingExplanation? = explanations[id]
}
