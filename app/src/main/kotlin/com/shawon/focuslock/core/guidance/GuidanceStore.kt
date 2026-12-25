package com.shawon.focuslock.core.guidance

import android.content.Context
import android.content.SharedPreferences
import com.shawon.focuslock.core.common.AppJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GuidanceStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()
    private val _state = MutableStateFlow(readState())
    val state: StateFlow<GuidanceState> = _state.asStateFlow()

    fun current(): GuidanceState = _state.value

    fun shouldAutoShowIntro(): Boolean {
        val s = _state.value
        return !s.introTourCompleted && !s.introTourDismissed
    }

    fun shouldAutoShowTour(tourId: TourId): Boolean {
        val s = _state.value
        return tourId.storageKey !in s.completedTours && tourId.storageKey !in s.dismissedTours
    }

    fun resetAllTours() {
        update { GuidanceState() }
    }

    fun isTourCompleted(tourId: TourId): Boolean =
        tourId.storageKey in _state.value.completedTours

    fun markIntroCompleted() {
        update {
            it.copy(
                introTourCompleted = true,
                completedTours = it.completedTours + TourId.INTRO.storageKey,
            )
        }
    }

    fun markIntroDismissed() {
        update {
            it.copy(
                introTourDismissed = true,
                dismissedTours = it.dismissedTours + TourId.INTRO.storageKey,
            )
        }
    }

    fun markTourCompleted(tourId: TourId) {
        if (tourId == TourId.INTRO) {
            markIntroCompleted()
            return
        }
        update {
            it.copy(
                completedTours = it.completedTours + tourId.storageKey,
            )
        }
    }

    fun markTourDismissed(tourId: TourId) {
        if (tourId == TourId.INTRO) {
            markIntroDismissed()
            return
        }
        update {
            it.copy(
                dismissedTours = it.dismissedTours + tourId.storageKey,
            )
        }
    }

    private fun update(transform: (GuidanceState) -> GuidanceState) {
        synchronized(lock) {
            val next = transform(readState())
            prefs.edit()
                .putBoolean(KEY_INTRO_COMPLETED, next.introTourCompleted)
                .putBoolean(KEY_INTRO_DISMISSED, next.introTourDismissed)
                .putString(KEY_COMPLETED_TOURS, AppJson.encodeStringSet(next.completedTours))
                .putString(KEY_DISMISSED_TOURS, AppJson.encodeStringSet(next.dismissedTours))
                .apply()
            _state.value = next
        }
    }

    private fun readState(): GuidanceState {
        return GuidanceState(
            introTourCompleted = prefs.getBoolean(KEY_INTRO_COMPLETED, false),
            introTourDismissed = prefs.getBoolean(KEY_INTRO_DISMISSED, false),
            completedTours = AppJson.decodeStringSet(prefs.getString(KEY_COMPLETED_TOURS, null)),
            dismissedTours = AppJson.decodeStringSet(prefs.getString(KEY_DISMISSED_TOURS, null)),
        )
    }

    companion object {
        private const val PREFS_NAME = "focuslock_guidance"
        private const val KEY_INTRO_COMPLETED = "intro_completed"
        private const val KEY_INTRO_DISMISSED = "intro_dismissed"
        private const val KEY_COMPLETED_TOURS = "completed_tours_json"
        private const val KEY_DISMISSED_TOURS = "dismissed_tours_json"
    }
}
