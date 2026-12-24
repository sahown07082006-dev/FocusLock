package com.shawon.focuslock.core.guidance

enum class TourId(val storageKey: String, val title: String) {
    INTRO("intro", "Welcome to FocusLock"),
    HOME("home", "Home"),
    ACTIVE_SESSION("active_session", "Active Session"),
    ROUTINES("routines", "Routines"),
    ROUTINE_EDITOR("routine_editor", "Routine Editor"),
    APP_PICKER("app_picker", "App Picker"),
    INSIGHTS("insights", "Insights"),
    PROGRESS("progress", "Progress"),
    SETTINGS("settings", "Settings"),
    SETTINGS_PROTECTION("settings_protection", "Protection"),
    SETTINGS_STRICT_MODE("settings_strict_mode", "Strict Mode"),
    SETTINGS_FOCUS("settings_focus", "Focus Defaults"),
    SETTINGS_ROUTINES("settings_routines", "Routine Settings"),
    SETTINGS_APPEARANCE("settings_appearance", "Appearance"),
    SETTINGS_PRIVACY_DATA("settings_privacy_data", "Privacy & Data"),
    SETTINGS_ABOUT("settings_about", "About & Updates"),
    ONBOARDING_GOAL("onboarding_goal", "Primary Focus"),
    ONBOARDING_ESSENTIALS("onboarding_essentials", "Essential Apps"),
    ONBOARDING_HOW_IT_WORKS("onboarding_how_it_works", "How Protection Works"),
    ONBOARDING_PERMISSIONS("onboarding_permissions", "Permissions Setup"),
    ONBOARDING_READY("onboarding_ready", "Ready Check");

    fun localizedTitle(isBangla: Boolean): String = if (!isBangla) title else when (this) {
        INTRO -> "FocusLock-এ স্বাগতম"
        HOME -> "হোম"
        ACTIVE_SESSION -> "সক্রিয় সেশন"
        ROUTINES -> "রুটিন"
        ROUTINE_EDITOR -> "রুটিন এডিটর"
        APP_PICKER -> "অ্যাপ বাছাই"
        INSIGHTS -> "বিশ্লেষণ"
        PROGRESS -> "অগ্রগতি"
        SETTINGS -> "সেটিংস"
        SETTINGS_PROTECTION -> "সুরক্ষা"
        SETTINGS_STRICT_MODE -> "কঠোর মোড"
        SETTINGS_FOCUS -> "ফোকাস ডিফল্ট"
        SETTINGS_ROUTINES -> "রুটিন সেটিংস"
        SETTINGS_APPEARANCE -> "চেহারা ও ভাষা"
        SETTINGS_PRIVACY_DATA -> "গোপনীয়তা ও ডেটা"
        SETTINGS_ABOUT -> "সম্পর্কে ও আপডেট"
        ONBOARDING_GOAL -> "মূল ফোকাস"
        ONBOARDING_ESSENTIALS -> "প্রয়োজনীয় অ্যাপ"
        ONBOARDING_HOW_IT_WORKS -> "সুরক্ষা যেভাবে কাজ করে"
        ONBOARDING_PERMISSIONS -> "অনুমতি সেটআপ"
        ONBOARDING_READY -> "প্রস্তুতি যাচাই"
    }
}

data class TourStep(
    val id: String,
    val targetId: String,
    val title: String,
    val description: String,
    val onlyIfTargetVisible: Boolean = false,
)

data class ScreenLearnInfo(
    val title: String,
    val purpose: String,
    val keyPoints: List<String>,
)

data class TourDefinition(
    val tourId: TourId,
    val learnInfo: ScreenLearnInfo,
    val steps: List<TourStep>,
)

data class SettingExplanation(
    val id: String,
    val title: String,
    val whatItDoes: String,
    val whenOn: String? = null,
    val whenOff: String? = null,
    val requirements: String? = null,
    val limitations: String? = null,
)

data class GuidanceState(
    val introTourCompleted: Boolean = false,
    val introTourDismissed: Boolean = false,
    val completedTours: Set<String> = emptySet(),
    val dismissedTours: Set<String> = emptySet(),
)
