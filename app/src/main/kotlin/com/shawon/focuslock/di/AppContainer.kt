package com.shawon.focuslock.di

import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import com.shawon.focuslock.blocking.BlockingController
import com.shawon.focuslock.blocking.FocusAccessibilityService
import com.shawon.focuslock.blocking.SystemPackagesResolver
import com.shawon.focuslock.core.guidance.GuidanceStore
import com.shawon.focuslock.core.hardware.FlashlightController
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.SessionClock
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.ThemeMode
import com.shawon.focuslock.core.time.SystemSessionClock
import com.shawon.focuslock.data.backup.BackupManager
import com.shawon.focuslock.data.cache.InstalledAppsRepository
import com.shawon.focuslock.data.local.database.FocusLockDatabase
import com.shawon.focuslock.data.local.datastore.PreferencesStore
import com.shawon.focuslock.data.repository.RoutineRepository
import com.shawon.focuslock.data.repository.SessionRepository
import com.shawon.focuslock.scheduler.routines.RoutineSchedulerEngine
import com.shawon.focuslock.session.ProtectionStatusManager
import com.shawon.focuslock.session.SessionCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val clock: SessionClock = SystemSessionClock
    val database: FocusLockDatabase = FocusLockDatabase(appContext)
    val preferencesStore: PreferencesStore = PreferencesStore(appContext)
    val guidanceStore: GuidanceStore = GuidanceStore(appContext)
    val sessionRepository: SessionRepository = SessionRepository(database, preferencesStore)
    val routineRepository: RoutineRepository = RoutineRepository(database)
    val installedAppsRepository: InstalledAppsRepository = InstalledAppsRepository(appContext)
    val systemPackagesResolver: SystemPackagesResolver = SystemPackagesResolver(appContext)
    val flashlightController: FlashlightController = FlashlightController(appContext)

    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var warmedUp = false

    lateinit var blockingController: BlockingController
        private set

    lateinit var sessionCoordinator: SessionCoordinator
        private set

    lateinit var protectionStatusManager: ProtectionStatusManager
        private set

    lateinit var routineSchedulerEngine: RoutineSchedulerEngine
        private set

    val backupManager: BackupManager

    init {
        sessionCoordinator = SessionCoordinator(
            context = appContext,
            clock = clock,
            sessionRepository = sessionRepository,
            preferencesStore = preferencesStore,
            readBootCount = ::readBootCount,
            onProtectionRefresh = {
                if (::protectionStatusManager.isInitialized) {
                    protectionStatusManager.refresh()
                }
            },
            blockingControllerProvider = { blockingController },
            onSessionEndedHook = { flashlightController.turnOffSafely() },
        )

        blockingController = BlockingController(
            context = appContext,
            systemPackagesResolver = systemPackagesResolver,
            isSessionActive = { sessionCoordinator.isSessionActive() },
            currentAllowedPackages = {
                val rec = sessionCoordinator.state.value.record
                if (rec != null) {
                    rec.allowedPackages
                } else {
                    val p = preferencesStore.current()
                    if (p.blockingMode == BlockingMode.BLOCKLIST) p.blockedPackages else p.allowedPackages
                }
            },
            currentBlockingMode = {
                sessionCoordinator.state.value.record?.blockingMode
                    ?: preferencesStore.current().blockingMode
            },
            currentRemainingMillis = { sessionCoordinator.currentRemainingMillis() },
            isProtectionAvailable = {
                (PermissionManager.isAccessibilityEnabledInSettings(appContext) &&
                    FocusAccessibilityService.isConnected.value) ||
                    PermissionManager.isUsageAccessGranted(appContext)
            },
            isSettingsBlockedInStrictMode = {
                val p = preferencesStore.current()
                val recStrict = sessionCoordinator.state.value.record?.strictLocked == true
                (p.strictModeEnabled || recStrict) && p.blockSettingsInStrictMode
            },
            stringsProvider = { AppStringsProvider.get(appContext, preferencesStore.current().language) },
            isDarkThemeProvider = {
                when (preferencesStore.current().themeMode) {
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                    ThemeMode.SYSTEM -> {
                        val mask = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                        mask == Configuration.UI_MODE_NIGHT_YES
                    }
                }
            },
            currentIntentionProvider = { sessionCoordinator.state.value.record?.intention },
        )

        protectionStatusManager = ProtectionStatusManager(
            context = appContext,
            isSessionActive = { sessionCoordinator.isSessionActive() },
            isRecoveryRequired = { sessionCoordinator.state.value.needsRecovery },
            isStealthModeEnabled = { preferencesStore.current().stealthModeNoFgs },
            stringsProvider = { AppStringsProvider.get(appContext, preferencesStore.current().language).protection },
        )

        routineSchedulerEngine = RoutineSchedulerEngine(
            context = appContext,
            routineRepository = routineRepository,
            preferencesStore = preferencesStore,
            sessionCoordinator = sessionCoordinator,
        )

        backupManager = BackupManager(
            preferencesStore = preferencesStore,
            routineRepository = routineRepository,
            sessionRepository = sessionRepository,
            routineSchedulerEngine = routineSchedulerEngine,
            protectionStatusManager = protectionStatusManager,
        )
    }

    fun warmUpAsync() {
        if (warmedUp) return
        warmedUp = true
        startupScope.launch {
            preferencesStore.maybeRefillDailyParachute()
            systemPackagesResolver.refresh()
            sessionCoordinator.recoverNow()
            sessionRepository.refreshHistory()
            routineRepository.refresh()
            protectionStatusManager.refresh()
        }
    }

    fun readBootCount(): Int {
        return try {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.BOOT_COUNT, -1)
        } catch (_: Exception) {
            -1
        }
    }
}
