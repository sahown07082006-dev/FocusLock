package com.shawon.focuslock.core.guidance

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

@Stable
@OptIn(ExperimentalFoundationApi::class)
class TourController(
    private val guidanceStore: GuidanceStore,
) {
    var activeTour by mutableStateOf<TourId?>(null)
        private set

    var currentStepIndex by mutableIntStateOf(0)
        private set

    var helpSheetTour by mutableStateOf<TourId?>(null)
        private set

    var learnDialogTour by mutableStateOf<TourId?>(null)
        private set

    var activeExplanation by mutableStateOf<SettingExplanation?>(null)
        private set

    // Plain non-observable map: zero Compose snapshot writes or recompositions when no tour is running
    private val targetBounds = HashMap<String, Rect>()
    private val bringIntoViewMap = HashMap<String, BringIntoViewRequester>()

    // Observable state updated ONLY for the single currently highlighted target during an active tour
    private var activeTargetBounds by mutableStateOf<Rect?>(null)

    val currentSteps: List<TourStep>
        get() = activeTour?.let { GuidanceContent.tourSteps(it) } ?: emptyList()

    val currentStep: TourStep?
        get() = currentSteps.getOrNull(currentStepIndex)

    fun currentTargetRect(): Rect? = activeTargetBounds

    fun openHelpMenu(tourId: TourId) {
        activeExplanation = null
        learnDialogTour = null
        helpSheetTour = tourId
    }

    fun closeHelpMenu() {
        helpSheetTour = null
    }

    fun openLearnDialog(tourId: TourId) {
        helpSheetTour = null
        learnDialogTour = tourId
    }

    fun closeLearnDialog() {
        learnDialogTour = null
    }

    fun showExplanation(id: String) {
        GuidanceContent.getExplanation(id)?.let {
            activeExplanation = it
        }
    }

    fun dismissExplanation() {
        activeExplanation = null
    }

    fun startTour(tourId: TourId, initialStep: Int = 0) {
        helpSheetTour = null
        learnDialogTour = null
        activeExplanation = null
        val steps = GuidanceContent.tourSteps(tourId)
        if (steps.isEmpty()) return
        activeTour = tourId
        currentStepIndex = initialStep.coerceIn(0, steps.lastIndex)
        syncActiveTargetBounds()
    }

    fun restoreTourState(tourId: TourId?, stepIdx: Int) {
        if (tourId == null) return
        val steps = GuidanceContent.tourSteps(tourId)
        if (steps.isEmpty()) return
        activeTour = tourId
        currentStepIndex = stepIdx.coerceIn(0, steps.lastIndex)
        syncActiveTargetBounds()
    }

    fun nextStep() {
        val tour = activeTour ?: return
        val steps = GuidanceContent.tourSteps(tour)
        if (currentStepIndex < steps.lastIndex) {
            currentStepIndex += 1
            syncActiveTargetBounds()
        } else {
            finishTour()
        }
    }

    fun previousStep() {
        if (currentStepIndex > 0) {
            currentStepIndex -= 1
            syncActiveTargetBounds()
        }
    }

    fun skipTour() {
        val tour = activeTour ?: return
        guidanceStore.markTourDismissed(tour)
        clearActiveTourState()
    }

    fun finishTour() {
        val tour = activeTour ?: return
        guidanceStore.markTourCompleted(tour)
        clearActiveTourState()
    }

    fun dismissTourOnNavigation() {
        clearActiveTourState()
        helpSheetTour = null
        learnDialogTour = null
    }

    fun dismissAll() {
        clearActiveTourState()
        helpSheetTour = null
        learnDialogTour = null
        activeExplanation = null
    }

    fun registerBounds(targetId: String, rect: Rect) {
        if (rect.width <= 0f || rect.height <= 0f) return
        targetBounds[targetId] = rect
        if (activeTour != null && targetId == currentStep?.targetId && activeTargetBounds != rect) {
            activeTargetBounds = rect
        }
    }

    fun getOrCreateRequester(targetId: String): BringIntoViewRequester {
        return bringIntoViewMap.getOrPut(targetId) { BringIntoViewRequester() }
    }

    suspend fun ensureCurrentTargetVisible() {
        val id = currentStep?.targetId ?: return
        if (id == "intro") return
        runCatching {
            bringIntoViewMap[id]?.bringIntoView()
        }
        syncActiveTargetBounds()
    }

    private fun syncActiveTargetBounds() {
        val id = currentStep?.targetId
        activeTargetBounds = if (id == null || id == "intro") null else targetBounds[id]
    }

    private fun clearActiveTourState() {
        activeTour = null
        currentStepIndex = 0
        activeTargetBounds = null
    }
}

val LocalTourController = compositionLocalOf<TourController?> { null }

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tourTarget(
    controller: TourController?,
    targetId: String,
): Modifier {
    if (controller == null) return this
    return composed {
        val requester = remember(controller, targetId) {
            controller.getOrCreateRequester(targetId)
        }
        this
            .bringIntoViewRequester(requester)
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    controller.registerBounds(targetId, coords.boundsInRoot())
                }
            }
    }
}
