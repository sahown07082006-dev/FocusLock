package com.shawon.focuslock.core.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusIconButton
import com.shawon.focuslock.core.designsystem.FocusLockTheme
import com.shawon.focuslock.core.designsystem.FocusMotion
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSegmentedControl
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.guidance.GuidanceContent
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.GuidedTourHostOverlay
import com.shawon.focuslock.core.guidance.LearnScreenDialog
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.ScreenHelpBottomSheet
import com.shawon.focuslock.core.guidance.SettingExplanationSheet
import com.shawon.focuslock.core.guidance.TourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.update.AppUpdater
import com.shawon.focuslock.core.update.ReleaseUpdateInfo
import com.shawon.focuslock.core.update.UpdateCheckResult
import com.shawon.focuslock.core.share.ShareCardMode
import com.shawon.focuslock.features.settings.InAppUpdateDialog
import com.shawon.focuslock.features.share.ShareCardSheet
import com.shawon.focuslock.di.AppContainer
import com.shawon.focuslock.domain.model.ActiveSessionSnapshot
import com.shawon.focuslock.domain.model.BlockingMode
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
import com.shawon.focuslock.data.local.datastore.FocusTemplatesStore
import com.shawon.focuslock.session.PomodoroManager
import com.shawon.focuslock.session.PomodoroPhase
import com.shawon.focuslock.session.SessionResult
import com.shawon.focuslock.session.UninstallLockManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", AppIcons.Home),
    ROUTINES("Routines", AppIcons.Routine),
    STATS("Stats", AppIcons.Progress),
    SETTINGS("Settings", AppIcons.Settings),
}

private fun MainTab.localizedLabel(strings: com.shawon.focuslock.core.i18n.AppStrings): String = when (this) {
    MainTab.HOME -> strings.nav.home
    MainTab.ROUTINES -> strings.nav.routines
    MainTab.STATS -> if (strings.isBangla) "অগ্রগতি" else "Stats"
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
    val intention: String?,
    val strictLocked: Boolean,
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
            intention = s.record?.intention,
            strictLocked = s.record?.strictLocked == true,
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
        PomodoroManager.load(context)
    }
    val templatesStore = remember(context) { FocusTemplatesStore(context) }
    val templates by templatesStore.templates.collectAsState()
    val pomodoroState by PomodoroManager.state.collectAsState()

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
        coarseSession.strictLocked,
        prefs.strictModeEnabled,
        uninstallLockUntilMs,
        resumeTick,
    ) {
        CommitmentGuard.evaluate(
            context = context,
            routines = routines,
            isSessionActive = coarseSession.isRunning,
            strictModeEnabled = prefs.strictModeEnabled || coarseSession.strictLocked,
        )
    }

    val stats = remember(history, prefs.qualifyingMinutesPerDay) {
        StatsCalculator.calculate(
            sessions = history,
            qualifyingMinutesPerDay = prefs.qualifyingMinutesPerDay,
        )
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var statsSubTab by rememberSaveable { mutableIntStateOf(0) }
    var pickerTarget by rememberSaveable { mutableStateOf(AppPickerTarget.NONE) }
    var routineDraft by remember { mutableStateOf<RoutineEditorDraft?>(null) }
    var showSessionHealthDialog by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var shareSheetMode by remember { mutableStateOf<ShareCardMode?>(null) }
    var shareSheetNote by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    var homeSelectedMinutes by rememberSaveable { mutableIntStateOf(prefs.defaultDurationMinutes.coerceIn(1, 4320)) }
    var lastDefaultDuration by rememberSaveable { mutableIntStateOf(prefs.defaultDurationMinutes) }
    var homeIntention by rememberSaveable { mutableStateOf("") }
    var homePendingStrict by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(prefs.defaultDurationMinutes) {
        if (prefs.defaultDurationMinutes != lastDefaultDuration) {
            lastDefaultDuration = prefs.defaultDurationMinutes
            homeSelectedMinutes = prefs.defaultDurationMinutes.coerceIn(1, 4320)
        }
    }

    LaunchedEffect(prefs.onboardingCompleted, prefs.autoUpdateCheckEnabled, coarseSession.isRunning) {
        if (!prefs.onboardingCompleted || !prefs.autoUpdateCheckEnabled || coarseSession.isRunning) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val intervalMs = 24L * 60L * 60L * 1000L
        if (availableUpdate != null || (now - prefs.lastUpdateCheckMs) < intervalMs) return@LaunchedEffect
        when (val res = AppUpdater.checkLatestRelease(context)) {
            is UpdateCheckResult.Available -> {
                container.preferencesStore.update { it.copy(lastUpdateCheckMs = now) }
                if (res.info.latestVersion != prefs.dismissedUpdateVersion) {
                    availableUpdate = res.info
                }
            }
            is UpdateCheckResult.UpToDate -> {
                container.preferencesStore.update { it.copy(lastUpdateCheckMs = now) }
            }
            is UpdateCheckResult.Error -> Unit
        }
    }

    // Dismiss any active tour safely when navigating or when a focus session begins
    LaunchedEffect(currentTab, pickerTarget, routineDraft != null) {
        tourController.dismissTourOnNavigation()
    }
    LaunchedEffect(prefs.language) {
        container.protectionStatusManager.refresh()
    }
    LaunchedEffect(coarseSession.isRunning) {
        if (coarseSession.isRunning) {
            tourController.dismissAll()
            shareSheetMode = null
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
                        val activeMode = if (isRoutinePicker) {
                            routineDraft?.blockingMode ?: BlockingMode.ALLOWLIST
                        } else {
                            prefs.blockingMode
                        }
                        val initial = if (isRoutinePicker) {
                            routineDraft?.allowedPackages ?: emptySet()
                        } else if (activeMode == BlockingMode.BLOCKLIST) {
                            prefs.blockedPackages
                        } else {
                            prefs.allowedPackages
                        }
                        val lockedForDefaults = !isRoutinePicker && lockState.isEssentialExpansionLocked
                        val allowAdd = !lockedForDefaults || activeMode == BlockingMode.BLOCKLIST
                        val allowRemove = !lockedForDefaults || activeMode == BlockingMode.ALLOWLIST
                        val pickerTitle = when {
                            isRoutinePicker -> rootStrings.picker.routineAppsTitle
                            activeMode == BlockingMode.BLOCKLIST -> if (rootStrings.isBangla) "ব্লক করার অ্যাপ" else "Blocked apps"
                            else -> rootStrings.picker.selectAppsTitle
                        }

                        val pickerSubtitle = if (activeMode == BlockingMode.BLOCKLIST) {
                            if (rootStrings.isBangla) "ফোকাস সেশনে এই অ্যাপগুলো ব্লক থাকবে।" else "Blocked during focus sessions."
                        } else {
                            rootStrings.picker.subtitle
                        }
                        AppPickerScreen(
                            title = pickerTitle,
                            subtitle = pickerSubtitle,
                            initialSelected = initial,
                            installedAppsRepository = container.installedAppsRepository,
                            allowAddingNew = allowAdd,
                            allowRemovingExisting = allowRemove,
                            blockingMode = activeMode,
                            modeToggleVisible = true,
                            modeSwitchLocked = lockedForDefaults,
                            onModeChange = { nextMode ->
                                if (isRoutinePicker) {
                                    routineDraft = routineDraft?.copy(blockingMode = nextMode)
                                } else if (!lockedForDefaults) {
                                    container.preferencesStore.update { it.copy(blockingMode = nextMode) }
                                }
                            },
                            onSave = { selected ->
                                if (isRoutinePicker) {
                                    routineDraft = routineDraft?.copy(allowedPackages = selected)
                                } else {
                                    container.preferencesStore.update { cur ->
                                        if (cur.blockingMode == BlockingMode.BLOCKLIST) {
                                            val safeSet = if (lockState.isEssentialExpansionLocked) selected.union(cur.blockedPackages) else selected
                                            cur.copy(blockedPackages = safeSet)
                                        } else {
                                            val safeSet = if (lockState.isEssentialExpansionLocked) selected.intersect(cur.allowedPackages) else selected
                                            cur.copy(allowedPackages = safeSet)
                                        }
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
                                    scope.launch {
                                        val res = container.sessionCoordinator.startSession(prefs.focusGoal.suggestedMinutes)
                                        if (res is SessionResult.Error) {
                                            snackbarHostState.showSnackbar(res.message)
                                        }
                                    }
                                }
                            },
                        )
                    }

                    coarseSession.isRunning && coarseSession.recordId != null -> {
                        val blockingState by container.blockingController.state.collectAsState()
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
                                    strictModeEnabled = prefs.strictModeEnabled || coarseSession.strictLocked,
                                    exitCooldownSeconds = prefs.exitCooldownSeconds,
                                    blockedAttempts = blockingState.blockedAttemptCount,
                                    intention = coarseSession.intention,
                                    onLockStrictNow = {
                                        scope.launch { container.sessionCoordinator.lockStrictModeNow() }
                                    },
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
                                    onShareCard = {
                                        shareSheetNote = coarseSession.lastCompletedRecord?.intention.orEmpty()
                                        shareSheetMode = ShareCardMode.TODAY
                                    },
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
                            snackbarHost = { SnackbarHost(snackbarHostState) },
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
                                            val isSelected = tab == currentTab
                                            val iconScale by animateFloatAsState(
                                                targetValue = if (motionEnabled && isSelected) 1.06f else 1f,
                                                animationSpec = FocusMotion.SpringSnappy,
                                                label = "navIconScale",
                                            )
                                            NavigationBarItem(
                                                selected = tab == currentTab,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = tab.icon,
                                                        contentDescription = tabLabel,
                                                        modifier = Modifier.size(20.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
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
                                                    indicatorColor = FocusTheme.palette.accentSoft,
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
                                        initialSelectedMinutes = homeSelectedMinutes,
                                        onSelectedMinutesChange = { homeSelectedMinutes = it },
                                        allowedCount = if (prefs.blockingMode == BlockingMode.BLOCKLIST) prefs.blockedPackages.size else prefs.allowedPackages.size,
                                        hapticsEnabled = prefs.hapticsEnabled,
                                        protectionHealth = health,
                                        sessionSnapshot = liveSnapshot,
                                        todayMinutes = (stats.todayFocusedMs / 60_000L).toInt(),
                                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                                        currentStreakDays = stats.currentStreakDays,
                                        allowedPackages = if (prefs.blockingMode == BlockingMode.BLOCKLIST) prefs.blockedPackages else prefs.allowedPackages,
                                        blockingMode = prefs.blockingMode,
                                        installedAppsRepository = container.installedAppsRepository,
                                        onStartSession = { minutes ->
                                            val capturedIntention = homeIntention
                                            val capturedStrict = homePendingStrict
                                            scope.launch {
                                                val res = container.sessionCoordinator.startSession(
                                                    durationMinutes = minutes,
                                                    intention = capturedIntention,
                                                    strictLockedOverride = capturedStrict,
                                                )
                                                if (res is SessionResult.Error) {
                                                    snackbarHostState.showSnackbar(res.message)
                                                } else {
                                                    if (PomodoroManager.state.value.phase == PomodoroPhase.BREAK) {
                                                        PomodoroManager.cancel(context)
                                                    }
                                                    homeIntention = ""
                                                    homePendingStrict = false
                                                }
                                            }
                                        },
                                        onResumeRecovered = { scope.launch { container.sessionCoordinator.resumeRecoveredSession() } },
                                        onDismissRecovered = { scope.launch { container.sessionCoordinator.dismissRecoveredSession() } },
                                        onEditEssentials = { pickerTarget = AppPickerTarget.DEFAULTS },
                                        onOpenSettings = { currentTab = MainTab.SETTINGS },
                                        availableUpdate = availableUpdate,
                                        onOpenUpdate = { showUpdateDialog = true },
                                        onDismissUpdate = {
                                            val ver = availableUpdate?.latestVersion
                                            availableUpdate = null
                                            if (!ver.isNullOrBlank()) {
                                                container.preferencesStore.update { it.copy(dismissedUpdateVersion = ver) }
                                            }
                                        },
                                        intention = homeIntention,
                                        onIntentionChange = { homeIntention = it },
                                        pendingStrictLock = homePendingStrict,
                                        onPendingStrictLockChange = { homePendingStrict = it },
                                        templates = templates,
                                        onSaveTemplate = { name, dur, strict, goal ->
                                            templatesStore.saveCustom(name, dur, strict, goal)
                                        },
                                        onDeleteTemplate = { id -> templatesStore.deleteCustom(id) },
                                        pomodoroState = pomodoroState,
                                        onStartPomodoro = { f, b, c ->
                                            scope.launch {
                                                val first = PomodoroManager.start(context, f, b, c)
                                                val res = container.sessionCoordinator.startSession(
                                                    durationMinutes = first.focusMinutes,
                                                    intention = "Pomodoro ${first.currentCycle}/${first.totalCycles}",
                                                )
                                                if (res is SessionResult.Error) {
                                                    PomodoroManager.cancel(context)
                                                    Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        onSkipPomodoroBreak = {
                                            scope.launch {
                                                if (!container.sessionCoordinator.isSessionActive()) {
                                                    val next = PomodoroManager.advanceFromBreak(context)
                                                    if (next != null) {
                                                        container.sessionCoordinator.startSession(
                                                            durationMinutes = next.focusMinutes,
                                                            intention = "Pomodoro ${next.currentCycle}/${next.totalCycles}",
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onCancelPomodoro = { PomodoroManager.cancel(context) },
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
                                    MainTab.STATS -> {
                                        val ins = rootStrings.insights
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = FocusSpacing.screenHorizontal,
                                                        end = FocusSpacing.screenHorizontal,
                                                        top = FocusSpacing.md,
                                                    ),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = if (statsSubTab == 0) AppIcons.Progress else AppIcons.Trophy,
                                                        contentDescription = null,
                                                        tint = FocusTheme.palette.textPrimary,
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                    Spacer(Modifier.width(10.dp))
                                                    Text(
                                                        text = if (statsSubTab == 0) ins.insightsTitle else ins.progressTitle,
                                                        style = MaterialTheme.typography.headlineMedium,
                                                        color = FocusTheme.palette.textPrimary,
                                                    )
                                                }
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    FocusIconButton(
                                                        icon = AppIcons.Share,
                                                        contentDescription = if (rootStrings.isBangla) "ফটো কার্ড শেয়ার" else "Share photo card",
                                                        onClick = {
                                                            shareSheetNote = ""
                                                            shareSheetMode = if (statsSubTab == 0) ShareCardMode.WEEK else ShareCardMode.ALL_TIME
                                                        },
                                                        size = 38.dp,
                                                        iconSize = 18.dp,
                                                        tint = FocusTheme.palette.textSecondary,
                                                        containerColor = FocusTheme.palette.surface,
                                                        strokeColor = FocusTheme.palette.surfaceStroke.copy(alpha = 0.8f),
                                                    )
                                                    HelpIconButton(
                                                        onClick = {
                                                            tourController.openHelpMenu(
                                                                if (statsSubTab == 0) TourId.INSIGHTS else TourId.PROGRESS,
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(FocusSpacing.sm))
                                            FocusSegmentedControl(
                                                options = listOf(ins.insightsTitle, ins.progressTitle),
                                                selectedIndex = statsSubTab,
                                                onSelected = { statsSubTab = it },
                                                modifier = Modifier.padding(horizontal = FocusSpacing.screenHorizontal),
                                            )
                                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                                if (statsSubTab == 0) {
                                                    InsightsScreen(
                                                        stats = stats,
                                                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                                                        parachuteTokens = prefs.parachuteTokens,
                                                        maxParachuteTokens = prefs.maxParachuteTokens,
                                                        recentSessions = history,
                                                        showTitle = false,
                                                    )
                                                } else {
                                                    ProgressScreen(
                                                        stats = stats,
                                                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                                                        parachuteTokens = prefs.parachuteTokens,
                                                        maxParachuteTokens = prefs.maxParachuteTokens,
                                                        showTitle = false,
                                                        onShareTower = {
                                                            shareSheetNote = ""
                                                            shareSheetMode = ShareCardMode.ALL_TIME
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    MainTab.SETTINGS -> SettingsScreen(
                                        prefs = prefs,
                                        protectionHealth = health,
                                        lockState = lockState,
                                        resumeRefreshTick = resumeTick,
                                        onUpdatePrefs = { transform ->
                                            val liveRecordStrict = container.sessionCoordinator.state.value.record?.strictLocked == true
                                            val liveLock = CommitmentGuard.evaluate(
                                                context = context,
                                                routines = container.routineRepository.routines.value,
                                                isSessionActive = container.sessionCoordinator.isSessionActive(),
                                                strictModeEnabled = container.preferencesStore.current().strictModeEnabled || liveRecordStrict,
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
                                                    blockingMode = if (liveLock.isEssentialExpansionLocked) cur.blockingMode else proposed.blockingMode,
                                                    allowedPackages = if (liveLock.isEssentialExpansionLocked) proposed.allowedPackages.intersect(cur.allowedPackages) else proposed.allowedPackages,
                                                    blockedPackages = if (liveLock.isEssentialExpansionLocked) proposed.blockedPackages.union(cur.blockedPackages) else proposed.blockedPackages,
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
                                        onShareProgress = {
                                            shareSheetNote = ""
                                            shareSheetMode = if (stats.todayFocusedMs > 0L) ShareCardMode.TODAY else ShareCardMode.ALL_TIME
                                        },
                                        onShareAppCard = {
                                            shareSheetNote = ""
                                            shareSheetMode = ShareCardMode.PROMO
                                        },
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

                if (showUpdateDialog && availableUpdate != null) {
                    InAppUpdateDialog(
                        releasesFallbackUrl = "https://github.com/sahown07082006-dev/FocusLock/releases/latest",
                        preloadedInfo = availableUpdate,
                        resumeRefreshTick = resumeTick,
                        onDismiss = { showUpdateDialog = false },
                    )
                }

                shareSheetMode?.let { initialMode ->
                    ShareCardSheet(
                        sessions = history,
                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                        qualifyingMinutesPerDay = prefs.qualifyingMinutesPerDay,
                        initialMode = initialMode,
                        initialNote = shareSheetNote,
                        onDismiss = { shareSheetMode = null },
                    )
                }
            }
        }
    }
}
