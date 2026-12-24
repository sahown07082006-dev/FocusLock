package com.shawon.focuslock.core.i18n

import androidx.compose.runtime.Immutable

@Immutable
data class AppStrings(
    val isBangla: Boolean,
    val common: CommonStrings,
    val nav: NavStrings,
    val time: TimeStrings,
    val protection: ProtectionStrings,
    val home: HomeStrings,
    val session: SessionStrings,
    val routines: RoutinesStrings,
    val picker: PickerStrings,
    val insights: InsightsStrings,
    val onboarding: OnboardingStrings,
    val settings: SettingsStrings,
)

val StringsEn = AppStrings(
    isBangla = false,
    common = CommonStringsEn,
    nav = NavStringsEn,
    time = TimeStringsEn,
    protection = ProtectionStringsEn,
    home = HomeStringsEn,
    session = SessionStringsEn,
    routines = RoutinesStringsEn,
    picker = PickerStringsEn,
    insights = InsightsStringsEn,
    onboarding = OnboardingStringsEn,
    settings = SettingsStringsEn,
)

val StringsBn = AppStrings(
    isBangla = true,
    common = CommonStringsBn,
    nav = NavStringsBn,
    time = TimeStringsBn,
    protection = ProtectionStringsBn,
    home = HomeStringsBn,
    session = SessionStringsBn,
    routines = RoutinesStringsBn,
    picker = PickerStringsBn,
    insights = InsightsStringsBn,
    onboarding = OnboardingStringsBn,
    settings = SettingsStringsBn,
)
