package com.shawon.focuslock.core.guidance

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import kotlinx.coroutines.delay

@Stable
@OptIn(ExperimentalFoundationApi::class)
class TourController(
    private val guidanceStore: GuidanceStore,
) {
    var activeTour by mutableStateOf<TourId?>(null)
        private set

    var activeSteps by mutableStateOf<List<TourStep>>(emptyList())
        private set

    var currentStepIndex by mutableIntStateOf(0)
        private set

    var isSteppingForward by mutableStateOf(true)
        private set

    var helpSheetTour by mutableStateOf<TourId?>(null)
        private set

    var learnDialogTour by mutableStateOf<TourId?>(null)
        private set

    var activeExplanation by mutableStateOf<SettingExplanation?>(null)
        private set

    var isBangla: Boolean = false
    var autoToursEnabled by mutableStateOf(true)

    fun shouldAutoShow(tourId: TourId): Boolean = guidanceStore.shouldAutoShowTour(tourId)
    fun guidanceStateFlow() = guidanceStore.state

    // Plain non-observable maps: zero Compose snapshot writes when tour is closed
    private val targetBounds = HashMap<String, Rect>()
    private val bringIntoViewMap = HashMap<String, BringIntoViewRequester>()
    private var activeTargetBounds by mutableStateOf<Rect?>(null)

    val currentSteps: List<TourStep>
        get() = activeSteps

    val currentStep: TourStep?
        get() = activeSteps.getOrNull(currentStepIndex)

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
        GuidanceContent.getExplanation(id, isBangla)?.let {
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

        val rawSteps = GuidanceContent.tourSteps(tourId, isBangla)
        val filtered = rawSteps.filter { step ->
            !step.onlyIfTargetVisible || targetBounds.containsKey(step.targetId)
        }
        val finalSteps = if (filtered.isNotEmpty()) filtered else rawSteps
        if (finalSteps.isEmpty()) return

        isSteppingForward = true
        activeTour = tourId
        activeSteps = finalSteps
        currentStepIndex = initialStep.coerceIn(0, finalSteps.lastIndex)
        syncActiveTargetBounds()
    }

    fun restoreTourState(tourId: TourId?, stepIdx: Int) {
        if (tourId == null) return
        val rawSteps = GuidanceContent.tourSteps(tourId, isBangla)
        if (rawSteps.isEmpty()) return
        isSteppingForward = true
        activeTour = tourId
        activeSteps = rawSteps
        currentStepIndex = stepIdx.coerceIn(0, rawSteps.lastIndex)
        syncActiveTargetBounds()
    }

    fun nextStep() {
        if (activeTour == null) return
        if (currentStepIndex < activeSteps.lastIndex) {
            isSteppingForward = true
            currentStepIndex += 1
            syncActiveTargetBounds()
        } else {
            finishTour()
        }
    }

    fun previousStep() {
        if (currentStepIndex > 0) {
            isSteppingForward = false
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

    fun unregisterBounds(targetId: String) {
        targetBounds.remove(targetId)
        if (activeTour != null && targetId == currentStep?.targetId) {
            activeTargetBounds = null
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
        activeSteps = emptyList()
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
        DisposableEffect(controller, targetId) {
            onDispose {
                controller.unregisterBounds(targetId)
            }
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

@Composable
fun AutoStartTourEffect(
    tourId: TourId,
    enabled: Boolean = true,
    delayMs: Long = 320L,
) {
    val controller = LocalTourController.current ?: return
    val guidanceState by controller.guidanceStateFlow().collectAsState()
    LaunchedEffect(tourId, enabled, controller.autoToursEnabled, guidanceState.completedTours, guidanceState.dismissedTours) {
        if (!enabled || !controller.autoToursEnabled) return@LaunchedEffect
        if (!controller.shouldAutoShow(tourId)) return@LaunchedEffect
        delay(delayMs)
        if (controller.autoToursEnabled &&
            controller.activeTour == null &&
            controller.helpSheetTour == null &&
            controller.learnDialogTour == null &&
            controller.activeExplanation == null &&
            controller.shouldAutoShow(tourId)
        ) {
            controller.startTour(tourId)
        }
    }
}
