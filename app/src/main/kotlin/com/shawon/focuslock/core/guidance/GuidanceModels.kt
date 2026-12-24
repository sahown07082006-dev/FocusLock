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
    ONBOARDING_PERMISSIONS("onboarding_permissions", "Permissions Setup"),
}

data class TourStep(
    val id: String,
    val targetId: String,
    val title: String,
    val description: String,
)

data class ScreenLearnInfo(
    val title: String,
    val purpose: String,
    val keyPoints: List<String>,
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
