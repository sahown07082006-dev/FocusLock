package com.shawon.focuslock.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusLockTheme
import com.shawon.focuslock.core.designsystem.FocusMotion
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.guidance.GuidanceContent
import com.shawon.focuslock.core.guidance.GuidedTourHostOverlay
import com.shawon.focuslock.core.guidance.LearnScreenDialog
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.ScreenHelpBottomSheet
import com.shawon.focuslock.core.guidance.SettingExplanationSheet
import com.shawon.focuslock.core.guidance.TourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.di.AppContainer
import com.shawon.focuslock.domain.model.ActiveSessionSnapshot
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.usecase.StatsCalculator
import com.shawon.focuslock.features.apps.AppPickerScreen
import com.shawon.focuslock.features.home.HomeScreen
import com.shawon.focuslock.features.insights.InsightsScreen
import com.shawon.focuslock.features.insights.ProgressScreen
import com.shawon.focuslock.features.onboarding.OnboardingScreen
import com.shawon.focuslock.features.routines.RoutineEditorDraft
import com.shawon.focuslock.features.routines.RoutineEditorScreen
import com.shawon.focuslock.features.routines.RoutinesScreen
import com.shawon.focuslock.features.session.ActiveSessionScreen
import com.shawon.focuslock.features.session.SessionCompletionScreen
import com.shawon.focuslock.features.settings.SettingsScreen
import com.shawon.focuslock.session.CommitmentGuard
import com.shawon.focuslock.session.UninstallLockManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", AppIcons.Home),
    ROUTINES("Routines", AppIcons.Routine),
    INSIGHTS("Insights", AppIcons.Progress),
    PROGRESS("Progress", AppIcons.Trophy),
    SETTINGS("Settings", AppIcons.Settings),
}

private fun MainTab.localizedLabel(strings: com.shawon.focuslock.core.i18n.AppStrings): String = when (this) {
    MainTab.HOME -> strings.nav.home
    MainTab.ROUTINES -> strings.nav.routines
    MainTab.INSIGHTS -> strings.nav.insights
    MainTab.PROGRESS -> strings.nav.progress
    MainTab.SETTINGS -> strings.nav.settings
}

private enum class AppPickerTarget {
    NONE,
    DEFAULTS,
    ROUTINE_DRAFT,
}

private data class CoarseSessionUi(
    val isRunning: Boolean,
    val recordId: String?,
    val plannedEndWallMs: Long,
    val extensionsUsedToday: Int,
    val needsRecovery: Boolean,
    val recoveryRemainingMillis: Long,
    val lastCompletedRecord: SessionRecord?,
    val startError: String?,
    val interruptionNotice: String?,
) {
    companion object {
        fun from(s: ActiveSessionSnapshot) = CoarseSessionUi(
            isRunning = s.isRunning,
            recordId = s.record?.id,
            plannedEndWallMs = s.record?.plannedEndWallMs ?: 0L,
            extensionsUsedToday = s.extensionsUsedToday,
            needsRecovery = s.needsRecovery,
            recoveryRemainingMillis = if (s.needsRecovery) s.remainingMillis else 0L,
            lastCompletedRecord = s.lastCompletedRecord,
            startError = s.startError,
            interruptionNotice = s.interruptionNotice,
        )
    }
}

@Composable
fun FocusLockRoot(
    container: AppContainer,
    resumeTick: Int,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        UninstallLockManager.getLockUntilWallMs(context)
    }

    val prefs by container.preferencesStore.preferences.collectAsState()
    val guidanceState by container.guidanceStore.state.collectAsState()
    val coarseSession by remember(container) {
        container.sessionCoordinator.state
            .map { CoarseSessionUi.from(it) }
            .distinctUntilChanged()
    }.collectAsState(initial = CoarseSessionUi.from(container.sessionCoordinator.state.value))

    val health by container.protectionStatusManager.health.collectAsState()
    val history by container.sessionRepository.history.collectAsState()
    val routines by container.routineRepository.routines.collectAsState()
    val uninstallLockUntilMs by UninstallLockManager.lockUntilWallMs.collectAsState()
    val torchAvailable by container.flashlightController.isAvailable.collectAsState()
    val torchOn by container.flashlightController.isTorchOn.collectAsState()

    val tourController = remember(container.guidanceStore) { TourController(container.guidanceStore) }
    var savedTourKey by rememberSaveable { mutableStateOf<String?>(null) }
    var savedTourStep by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val restored = savedTourKey?.let { key -> TourId.entries.firstOrNull { it.storageKey == key } }
        if (restored != null) {
            tourController.restoreTourState(restored, savedTourStep)
        }
    }

    LaunchedEffect(tourController.activeTour, tourController.currentStepIndex) {
        savedTourKey = tourController.activeTour?.storageKey
        savedTourStep = tourController.currentStepIndex
    }

    val lockState = remember(
        routines,
        coarseSession.isRunning,
        prefs.strictModeEnabled,
        uninstallLockUntilMs,
        resumeTick,
    ) {
        CommitmentGuard.evaluate(
            context = context,
            routines = routines,
            isSessionActive = coarseSession.isRunning,
            strictModeEnabled = prefs.strictModeEnabled,
        )
    }

    val stats = remember(history, prefs.qualifyingMinutesPerDay) {
        StatsCalculator.calculate(
            sessions = history,
            qualifyingMinutesPerDay = prefs.qualifyingMinutesPerDay,
        )
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var pickerTarget by rememberSaveable { mutableStateOf(AppPickerTarget.NONE) }
    var routineDraft by remember { mutableStateOf<RoutineEditorDraft?>(null) }
    var showSessionHealthDialog by remember { mutableStateOf(false) }

    // Dismiss any active tour safely when navigating or when a focus session begins
    LaunchedEffect(currentTab, pickerTarget, routineDraft != null) {
        tourController.dismissTourOnNavigation()
    }
    LaunchedEffect(prefs.language) {
        container.protectionStatusManager.refresh()
    }
    LaunchedEffect(prefs.language) {
        container.protectionStatusManager.refresh()
    }
    LaunchedEffect(coarseSession.isRunning) {
        if (coarseSession.isRunning) {
            tourController.dismissAll()
        }
    }

    // Show Introductory Auto Tour ONCE after onboarding when safe (never during session/recovery)
    LaunchedEffect(
        prefs.onboardingCompleted,
        coarseSession.isRunning,
        coarseSession.needsRecovery,
        pickerTarget,
        routineDraft != null,
        guidanceState.introTourCompleted,
        guidanceState.introTourDismissed,
    ) {
        if (prefs.onboardingCompleted &&
            !coarseSession.isRunning &&
            !coarseSession.needsRecovery &&
            pickerTarget == AppPickerTarget.NONE &&
            routineDraft == null &&
            tourController.activeTour == null &&
            container.guidanceStore.shouldAutoShowIntro()
        ) {
            delay(220L)
            if (container.guidanceStore.shouldAutoShowIntro() &&
                !container.sessionCoordinator.isSessionActive() &&
                tourController.activeTour == null
            ) {
                // Per-screen first-visit auto-tours now replace the blocking intro popup
            }
        }
    }

    FocusLockTheme(
        themeMode = prefs.themeMode,
        animationsEnabled = prefs.animationsEnabled,
        appLanguage = prefs.language,
    ) {
        val motionEnabled = FocusTheme.animationsEnabled
        val rootStrings = FocusTheme.strings
        SideEffect {
            tourController.isBangla = rootStrings.isBangla
            tourController.autoToursEnabled = prefs.autoToursEnabled
        }
        CompositionLocalProvider(LocalTourController provides tourController) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    pickerTarget != AppPickerTarget.NONE -> {
                        val isRoutinePicker = pickerTarget == AppPickerTarget.ROUTINE_DRAFT
                        val initial = if (isRoutinePicker) {
                            routineDraft?.allowedPackages ?: emptySet()
                        } else {
                            prefs.allowedPackages
                        }
                        val allowAdd = isRoutinePicker || !lockState.isEssentialExpansionLocked

                        AppPickerScreen(
                            title = if (isRoutinePicker) rootStrings.picker.routineAppsTitle else rootStrings.picker.selectAppsTitle,
                            subtitle = rootStrings.picker.subtitle,
                            initialSelected = initial,
                            installedAppsRepository = container.installedAppsRepository,
                            allowAddingNew = allowAdd,
                            onSave = { selected ->
                                if (isRoutinePicker) {
                                    routineDraft = routineDraft?.copy(allowedPackages = selected)
                                } else {
                                    container.preferencesStore.update { cur ->
                                        val safeSet = if (lockState.isEssentialExpansionLocked) {
                                            selected.intersect(cur.allowedPackages)
                                        } else {
                                            selected
                                        }
                                        cur.copy(allowedPackages = safeSet)
                                    }
                                }
                                pickerTarget = AppPickerTarget.NONE
                            },
                            onBack = { pickerTarget = AppPickerTarget.NONE },
                        )
                    }

                    !prefs.onboardingCompleted -> {
                        OnboardingScreen(
                            selectedGoal = prefs.focusGoal,
                            selectedLanguage = prefs.language,
                            onSelectLanguage = { lang ->
                                container.preferencesStore.update { it.copy(language = lang) }
                            },
                            allowedCount = prefs.allowedPackages.size,
                            protectionHealth = health,
                            resumeRefreshTick = resumeTick,
                            onSelectGoal = { goal ->
                                container.preferencesStore.update {
                                    it.copy(focusGoal = goal, defaultDurationMinutes = goal.suggestedMinutes)
                                }
                            },
                            onOpenEssentialAppsPicker = { pickerTarget = AppPickerTarget.DEFAULTS },
                            onRefreshPermissions = { container.protectionStatusManager.refresh() },
                            onComplete = { startNow ->
                                container.preferencesStore.update { it.copy(onboardingCompleted = true) }
                                currentTab = MainTab.HOME
                                if (startNow) {
                                    scope.launch { container.sessionCoordinator.startSession(prefs.focusGoal.suggestedMinutes) }
                                }
                            },
                        )
                    }

                    coarseSession.isRunning && coarseSession.recordId != null -> {
                        Scaffold(containerColor = FocusTheme.palette.background) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                ActiveSessionScreen(
                                    snapshotFlow = container.sessionCoordinator.state,
                                    plannedEndWallMs = coarseSession.plannedEndWallMs,
                                    extensionsUsedToday = coarseSession.extensionsUsedToday,
                                    startError = coarseSession.startError,
                                    interruptionNotice = coarseSession.interruptionNotice,
                                    protectionHealth = health,
                                    parachuteTokens = prefs.parachuteTokens,
                                    extensionMinutes = prefs.extensionMinutes,
                                    dailyExtensionLimit = prefs.dailyExtensionLimit,
                                    strictModeEnabled = prefs.strictModeEnabled,
                                    exitCooldownSeconds = prefs.exitCooldownSeconds,
                                    flashlightAvailable = torchAvailable,
                                    flashlightOn = torchOn,
                                    onToggleFlashlight = { container.flashlightController.toggle() },
                                    onExtendSession = { scope.launch { container.sessionCoordinator.extendActiveSession() } },
                                    onConfirmParachuteExit = { scope.launch { container.sessionCoordinator.exitWithParachute() } },
                                    onOpenProtectionHealth = {
                                        container.protectionStatusManager.refresh()
                                        showSessionHealthDialog = true
                                    },
                                )
                            }
                        }

                        if (showSessionHealthDialog) {
                            val strings = FocusTheme.strings
                            val ss = strings.session
                            val lastPkg = container.blockingController.state.value.lastEvaluatedPackage
                            AlertDialog(
                                onDismissRequest = { showSessionHealthDialog = false },
                                shape = RoundedCornerShape(FocusRadius.modal),
                                containerColor = FocusTheme.palette.surface,
                                title = {
                                    Text(
                                        text = health.headline,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = FocusTheme.palette.textPrimary,
                                    )
                                },
                                text = {
                                    Column {
                                        Text(
                                            text = health.detail,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FocusTheme.palette.textSecondary,
                                        )
                                        Text(
                                            text = "\n${ss.healthAccLabel}: ${if (health.accessibilityEnabled) ss.healthLive else strings.common.off}\n${ss.healthOverlayLabel}: ${if (health.overlayGranted) ss.healthOn else strings.common.off}\n${ss.healthSettingsGuardLabel}: ${if (prefs.strictModeEnabled || prefs.blockSettingsInStrictMode) ss.healthArmed else strings.common.off}\n${ss.healthLastAppLabel}: ${lastPkg ?: strings.common.none}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FocusTheme.palette.textMuted,
                                        )
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = {
                                        showSessionHealthDialog = false
                                        PermissionManager.openAccessibilitySettings(context)
                                    }) { Text(ss.accessibilityWord, color = FocusTheme.palette.accent) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showSessionHealthDialog = false }) {
                                        Text(strings.common.close, color = FocusTheme.palette.textSecondary)
                                    }
                                },
                            )
                        }
                    }

                    coarseSession.lastCompletedRecord != null -> {
                        Scaffold(containerColor = FocusTheme.palette.background) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                SessionCompletionScreen(
                                    record = coarseSession.lastCompletedRecord!!,
                                    onDone = { container.sessionCoordinator.clearLastCompletedSummary() },
                                )
                            }
                        }
                    }

                    routineDraft != null -> {
                        val draft = routineDraft!!
                        val overlaps = remember(draft, routines) {
                            container.routineSchedulerEngine.findOverlaps(draft.toRoutine(), routines)
                        }
                        RoutineEditorScreen(
                            draft = draft,
                            overlaps = overlaps,
                            onDraftChange = { routineDraft = it },
                            onPickAllowedApps = { pickerTarget = AppPickerTarget.ROUTINE_DRAFT },
                            onSave = {
                                val saved = draft.toRoutine()
                                container.routineRepository.saveRoutine(saved)
                                val persisted = container.routineRepository.routines.value.firstOrNull { it.id == saved.id } ?: saved
                                if (persisted.enabled) {
                                    container.routineSchedulerEngine.scheduleRoutine(persisted)
                                } else {
                                    container.routineSchedulerEngine.cancelRoutine(persisted.id)
                                }
                                routineDraft = null
                            },
                            onBack = { routineDraft = null },
                        )
                    }

                    else -> {
                        BackHandler(enabled = currentTab != MainTab.HOME && tourController.activeTour == null) {
                            currentTab = MainTab.HOME
                        }
                        val liveSnapshot = container.sessionCoordinator.state.value
                        Scaffold(
                            containerColor = FocusTheme.palette.background,
                            bottomBar = {
                                Column {
                                    FocusDivider()
                                    NavigationBar(
                                        containerColor = FocusTheme.palette.background,
                                        tonalElevation = 0.dp,
                                    ) {
                                        val strings = FocusTheme.strings
                                        MainTab.entries.forEach { tab ->
                                            val tabLabel = tab.localizedLabel(strings)
                                            NavigationBarItem(
                                                selected = tab == currentTab,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = tab.icon,
                                                        contentDescription = tabLabel,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = tabLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Clip,
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = FocusTheme.palette.accent,
                                                    selectedTextColor = FocusTheme.palette.accent,
                                                    unselectedIconColor = FocusTheme.palette.textMuted,
                                                    unselectedTextColor = FocusTheme.palette.textMuted,
                                                    indicatorColor = Color.Transparent,
                                                ),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = { FocusMotion.tabTransition(motionEnabled) },
                                modifier = Modifier.fillMaxSize().padding(innerPadding),
                                label = "mainTab",
                            ) { tab ->
                                when (tab) {
                                    MainTab.HOME -> HomeScreen(
                                        defaultDurationMinutes = prefs.defaultDurationMinutes,
                                        allowedCount = prefs.allowedPackages.size,
                                        hapticsEnabled = prefs.hapticsEnabled,
                                        protectionHealth = health,
                                        sessionSnapshot = liveSnapshot,
                                        todayMinutes = (stats.todayFocusedMs / 60_000L).toInt(),
                                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                                        currentStreakDays = stats.currentStreakDays,
                                        allowedPackages = prefs.allowedPackages,
                                        installedAppsRepository = container.installedAppsRepository,
                                        onStartSession = { minutes -> scope.launch { container.sessionCoordinator.startSession(minutes) } },
                                        onResumeRecovered = { scope.launch { container.sessionCoordinator.resumeRecoveredSession() } },
                                        onDismissRecovered = { scope.launch { container.sessionCoordinator.dismissRecoveredSession() } },
                                        onEditEssentials = { pickerTarget = AppPickerTarget.DEFAULTS },
                                        onOpenSettings = { currentTab = MainTab.SETTINGS },
                                        onOpenProtectionHealth = { currentTab = MainTab.SETTINGS },
                                    )
                                    MainTab.ROUTINES -> RoutinesScreen(
                                        routines = routines,
                                        exactAlarmGranted = health.exactAlarmGranted,
                                        computeNextTriggerMillis = { r -> container.routineSchedulerEngine.computeNextTriggerMillis(r) },
                                        onToggleRoutine = { id, enabled ->
                                            val changed = container.routineRepository.toggleRoutine(id, enabled)
                                            if (changed) {
                                                val updated = container.routineRepository.routines.value.firstOrNull { it.id == id }
                                                if (updated != null && enabled) {
                                                    container.routineSchedulerEngine.scheduleRoutine(updated)
                                                } else {
                                                    container.routineSchedulerEngine.cancelRoutine(id)
                                                }
                                            }
                                        },
                                        onCreateRoutine = { routineDraft = RoutineEditorDraft() },
                                        onEditRoutine = { r -> routineDraft = RoutineEditorDraft.fromRoutine(r) },
                                        onDeleteRoutine = { id ->
                                            val deleted = container.routineRepository.deleteRoutine(id)
                                            if (deleted) {
                                                container.routineSchedulerEngine.cancelRoutine(id)
                                            }
                                        },
                                        onOpenExactAlarmSettings = { PermissionManager.openExactAlarmSettings(context) },
                                    )
                                    MainTab.INSIGHTS -> InsightsScreen(
                                        stats = stats,
                                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                                        parachuteTokens = prefs.parachuteTokens,
                                        maxParachuteTokens = prefs.maxParachuteTokens,
                                        recentSessions = history,
                                    )
                                    MainTab.PROGRESS -> ProgressScreen(
                                        stats = stats,
                                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                                        parachuteTokens = prefs.parachuteTokens,
                                        maxParachuteTokens = prefs.maxParachuteTokens,
                                        showTitle = true,
                                    )
                                    MainTab.SETTINGS -> SettingsScreen(
                                        prefs = prefs,
                                        protectionHealth = health,
                                        lockState = lockState,
                                        resumeRefreshTick = resumeTick,
                                        onUpdatePrefs = { transform ->
                                            val liveLock = CommitmentGuard.evaluate(
                                                context = context,
                                                routines = container.routineRepository.routines.value,
                                                isSessionActive = container.sessionCoordinator.isSessionActive(),
                                                strictModeEnabled = container.preferencesStore.current().strictModeEnabled,
                                            )
                                            container.preferencesStore.update { cur ->
                                                val proposed = transform(cur)
                                                proposed.copy(
                                                    strictModeEnabled = if (liveLock.isStrictModeLocked) (cur.strictModeEnabled || proposed.strictModeEnabled) else proposed.strictModeEnabled,
                                                    blockSettingsInStrictMode = if (liveLock.isStrictModeLocked) (cur.blockSettingsInStrictMode || proposed.blockSettingsInStrictMode) else proposed.blockSettingsInStrictMode,
                                                    powerMenuGuardInStrictMode = if (liveLock.isStrictModeLocked) (cur.powerMenuGuardInStrictMode || proposed.powerMenuGuardInStrictMode) else proposed.powerMenuGuardInStrictMode,
                                                    notificationShadeGuardInStrictMode = if (liveLock.isStrictModeLocked) (cur.notificationShadeGuardInStrictMode || proposed.notificationShadeGuardInStrictMode) else proposed.notificationShadeGuardInStrictMode,
                                                    lockScreenOnTamperInStrictMode = if (liveLock.isStrictModeLocked) (cur.lockScreenOnTamperInStrictMode || proposed.lockScreenOnTamperInStrictMode) else proposed.lockScreenOnTamperInStrictMode,
                                                    usageFallbackEnabled = if (liveLock.isStrictModeLocked) (cur.usageFallbackEnabled || proposed.usageFallbackEnabled) else proposed.usageFallbackEnabled,
                                                    stealthModeNoFgs = if (liveLock.isStrictModeLocked) cur.stealthModeNoFgs else proposed.stealthModeNoFgs,
                                                    exitCooldownSeconds = if (liveLock.isStrictModeLocked) maxOf(cur.exitCooldownSeconds, proposed.exitCooldownSeconds) else proposed.exitCooldownSeconds,
                                                    allowedPackages = if (liveLock.isEssentialExpansionLocked) proposed.allowedPackages.intersect(cur.allowedPackages) else proposed.allowedPackages,
                                                    dailyExtensionLimit = if (liveLock.isEssentialExpansionLocked) minOf(cur.dailyExtensionLimit, proposed.dailyExtensionLimit) else proposed.dailyExtensionLimit,
                                                )
                                            }
                                        },
                                        onStealthModeChanged = { container.sessionCoordinator.syncServiceMode() },
                                        onEditEssentials = { pickerTarget = AppPickerTarget.DEFAULTS },
                                        onRefreshHealth = { container.protectionStatusManager.refresh() },
                                        onExportBackupJson = { container.backupManager.exportJson() },
                                        onImportBackupJson = { raw ->
                                            container.backupManager.importJson(
                                                raw = raw,
                                                strictLocked = lockState.isStrictModeLocked,
                                                essentialLocked = lockState.isEssentialExpansionLocked,
                                            )
                                        },
                                        onDeleteAllData = {
                                            container.backupManager.wipeAllLocalData(uninstallLocked = lockState.uninstallLocked)
                                        },
                                        onResetTours = { container.guidanceStore.resetAllTours() },
                                        onRestartOnboarding = {
                                            container.preferencesStore.update { it.copy(onboardingCompleted = false) }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Spotlight / Intro Tour overlay (never rendered inside BlockScreenActivity)
                GuidedTourHostOverlay(controller = tourController)

                // Screen Help menu bottom sheet
                tourController.helpSheetTour?.let { tourId ->
                    ScreenHelpBottomSheet(
                        tourId = tourId,
                        isCompleted = container.guidanceStore.isTourCompleted(tourId),
                        showReplayIntro = !coarseSession.isRunning && prefs.onboardingCompleted,
                        onLearnScreen = { tourController.openLearnDialog(tourId) },
                        onStartTour = { tourController.startTour(tourId) },
                        onReplayIntro = { tourController.startTour(TourId.INTRO) },
                        onDismiss = { tourController.closeHelpMenu() },
                    )
                }

                // Screen Learn overview dialog
                tourController.learnDialogTour?.let { tourId ->
                    LearnScreenDialog(
                        info = GuidanceContent.screenLearnInfo(tourId, rootStrings.isBangla),
                        onStartTour = { tourController.startTour(tourId) },
                        onDismiss = { tourController.closeLearnDialog() },
                    )
                }

                // Contextual Setting / Permission explanation sheet
                tourController.activeExplanation?.let { explanation ->
                    SettingExplanationSheet(
                        explanation = explanation,
                        onDismiss = { tourController.dismissExplanation() },
                    )
                }
            }
        }
    }
}
