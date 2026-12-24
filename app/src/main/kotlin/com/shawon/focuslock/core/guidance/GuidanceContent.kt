package com.shawon.focuslock.core.guidance

import com.shawon.focuslock.features.apps.AppPickerGuidance
import com.shawon.focuslock.features.apps.AppPickerGuidanceBn
import com.shawon.focuslock.features.home.HomeGuidance
import com.shawon.focuslock.features.home.HomeGuidanceBn
import com.shawon.focuslock.features.insights.InsightsGuidanceBn
import com.shawon.focuslock.features.insights.ProgressGuidanceBn
import com.shawon.focuslock.features.onboarding.IntroGuidanceBn
import com.shawon.focuslock.features.onboarding.OnboardingEssentialsGuidanceBn
import com.shawon.focuslock.features.onboarding.OnboardingGoalGuidanceBn
import com.shawon.focuslock.features.onboarding.OnboardingHowGuidanceBn
import com.shawon.focuslock.features.onboarding.OnboardingPermsGuidanceBn
import com.shawon.focuslock.features.onboarding.OnboardingReadyGuidanceBn
import com.shawon.focuslock.features.routines.RoutineEditorGuidanceBn
import com.shawon.focuslock.features.routines.RoutinesGuidanceBn
import com.shawon.focuslock.features.session.ActiveSessionGuidanceBn
import com.shawon.focuslock.features.settings.SettingsGuidanceBn
import com.shawon.focuslock.features.insights.InsightsGuidance
import com.shawon.focuslock.features.onboarding.OnboardingGuidance
import com.shawon.focuslock.features.routines.RoutinesGuidance
import com.shawon.focuslock.features.session.SessionGuidance
import com.shawon.focuslock.features.settings.SettingsExplanations
import com.shawon.focuslock.features.settings.SettingsGuidance

object GuidanceContent {

    private val enDefinitions: Map<TourId, TourDefinition> = (
        listOf(
            OnboardingGuidance.introDefinition,
            OnboardingGuidance.goalDefinition,
            OnboardingGuidance.essentialsDefinition,
            OnboardingGuidance.howItWorksDefinition,
            OnboardingGuidance.permissionsDefinition,
            OnboardingGuidance.readyDefinition,
            HomeGuidance.homeDefinition,
            SessionGuidance.activeSessionDefinition,
            RoutinesGuidance.routinesDefinition,
            RoutinesGuidance.editorDefinition,
            AppPickerGuidance.pickerDefinition,
            InsightsGuidance.insightsDefinition,
            InsightsGuidance.progressDefinition,
        ) + SettingsGuidance.allDefinitions
        ).associateBy { it.tourId }

    private val bnDefinitions: MutableMap<TourId, TourDefinition> = mutableMapOf(
        TourId.HOME to HomeGuidanceBn,
        TourId.ACTIVE_SESSION to ActiveSessionGuidanceBn,
        TourId.APP_PICKER to AppPickerGuidanceBn,
        TourId.ROUTINES to RoutinesGuidanceBn,
        TourId.ROUTINE_EDITOR to RoutineEditorGuidanceBn,
        TourId.INSIGHTS to InsightsGuidanceBn,
        TourId.PROGRESS to ProgressGuidanceBn,
        TourId.INTRO to IntroGuidanceBn,
        TourId.ONBOARDING_GOAL to OnboardingGoalGuidanceBn,
        TourId.ONBOARDING_ESSENTIALS to OnboardingEssentialsGuidanceBn,
        TourId.ONBOARDING_HOW_IT_WORKS to OnboardingHowGuidanceBn,
        TourId.ONBOARDING_PERMISSIONS to OnboardingPermsGuidanceBn,
        TourId.ONBOARDING_READY to OnboardingReadyGuidanceBn,
    ).apply { SettingsGuidanceBn.all.forEach { put(it.tourId, it) } }

    fun registerBangla(vararg defs: TourDefinition) {
        defs.forEach { bnDefinitions[it.tourId] = it }
    }

    fun screenLearnInfo(tourId: TourId, isBangla: Boolean = false): ScreenLearnInfo {
        val def = if (isBangla) bnDefinitions[tourId] ?: enDefinitions[tourId] else enDefinitions[tourId]
        return def?.learnInfo ?: OnboardingGuidance.introDefinition.learnInfo
    }

    fun tourSteps(tourId: TourId, isBangla: Boolean = false): List<TourStep> {
        val def = if (isBangla) bnDefinitions[tourId] ?: enDefinitions[tourId] else enDefinitions[tourId]
        return def?.steps ?: emptyList()
    }

    fun getExplanation(id: String, isBangla: Boolean = false): SettingExplanation? {
        return SettingsExplanations.get(id, isBangla)
    }
}
