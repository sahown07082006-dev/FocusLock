package com.shawon.focuslock.blocking

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.admin.DeviceAdminHelper
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.session.SessionServiceBridge
import com.shawon.focuslock.session.UninstallLockManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FocusAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingHomeRunnable: Runnable? = null
    private var pendingVerifyRunnable: Runnable? = null
    private var pendingCurtainHomeRunnable: Runnable? = null

    private var cachedPowerManager: PowerManager? = null
    private var cachedKeyguardManager: KeyguardManager? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var shieldOverlay: UninstallShieldOverlay? = null

    @Volatile
    private var isScreenInteractive: Boolean = true

    @Volatile
    private var cachedAdminActive: Boolean = false

    @Volatile
    private var lastAdminCheckElapsedMs: Long = 0L

    private var lastPowerMenuDismissAtMs: Long = 0L
    private var lastPowerLockAtMs: Long = 0L
    private var lastShadeDismissAtMs: Long = 0L
    private var lastTamperScanAtMs: Long = 0L
    private var lastUninstallScanAtMs: Long = 0L
    private var lastSettingsEscapeAtMs: Long = 0L
    private var lastLauncherEscapeAtMs: Long = 0L
    private var lastHomeEjectAtMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        cachedPowerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        cachedKeyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        isScreenInteractive = cachedPowerManager?.isInteractive ?: true
        shieldOverlay = UninstallShieldOverlay(this)
        registerScreenReceiver()

        lastConnectedElapsedMs = SystemClock.elapsedRealtime()
        _isConnected.value = true
        val container = (application as? FocusLockApp)?.container
        if (container != null) {
            container.protectionStatusManager.refresh()
            container.sessionCoordinator.recoverIfNeeded()
        }
        PermissionManager.onAccessibilityConnected(this)
    }

    private fun registerScreenReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        isScreenInteractive = false
                        cancelPendingUninstallRunnables()
                        shieldOverlay?.hide()
                        (application as? FocusLockApp)?.container?.blockingController?.dismissOverlayImmediate()
                    }
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                        isScreenInteractive = true
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        screenReceiver = receiver
    }

    private fun isDeviceAdminActiveCached(): Boolean {
        val nowElapsed = SystemClock.elapsedRealtime()
        if (nowElapsed - lastAdminCheckElapsedMs > ADMIN_CACHE_MS) {
            cachedAdminActive = DeviceAdminHelper.isAdminActive(this)
            lastAdminCheckElapsedMs = nowElapsed
        }
        return cachedAdminActive
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val eventType = event.eventType
        val isWindowState = eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        val isWindowsChanged = eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        val isWindowContent = eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED

        if (!isWindowState && !isWindowsChanged && !isWindowContent) return

        if (!isScreenInteractive) {
            if (!isWindowState) return
            val interactiveNow = cachedPowerManager?.isInteractive ?: false
            if (!interactiveNow) return
            isScreenInteractive = true
        }

        val app = application as? FocusLockApp ?: return
        val container = app.container
        val sessionActive = container.sessionCoordinator.isSessionActive()
        val now = System.currentTimeMillis()
        val uninstallLocked = UninstallLockManager.isLocked(this, now)

        if (!sessionActive && !uninstallLocked) return

        val pkg = event.packageName?.toString()?.trim()
            ?: rootInActiveWindow?.packageName?.toString()?.trim()
            ?: return
        if (pkg.isEmpty() || pkg == packageName) return

        val isSettingsPkg = pkg in BlockDecisionEngine.SETTINGS_PACKAGES

        if (isWindowContent && !isSettingsPkg) return

        if (uninstallLocked) {
            val activeRootPkg = rootInActiveWindow?.packageName?.toString()?.trim()
            if (activeRootPkg != packageName) {
                val launcherPkgs = container.systemPackagesResolver.launcherPackages()
                val isLauncherEvent = isWindowState && !isSettingsPkg && pkg in launcherPkgs

                if ((isSettingsPkg || isLauncherEvent) && cachedKeyguardManager?.isKeyguardLocked != true) {
                    val cooldownPassed = if (isSettingsPkg) {
                        isWindowState || (now - lastUninstallScanAtMs > UNINSTALL_CONTENT_SCAN_MS)
                    } else {
                        (now - lastLauncherEscapeAtMs) > LAUNCHER_ESCAPE_COOLDOWN_MS
                    }

                    if (cooldownPassed) {
                        if (isSettingsPkg) lastUninstallScanAtMs = now
                        val hit = if (isSettingsPkg) {
                            SettingsTamperDetector.isFocusLockUninstallProtectionScreen(
                                rootInActiveWindow = rootInActiveWindow,
                                windows = windows,
                                allowedPackages = BlockDecisionEngine.SETTINGS_PACKAGES,
                                isDeviceAdminActive = isDeviceAdminActiveCached(),
                            )
                        } else {
                            SettingsTamperDetector.isLauncherUninstallConfirmationScreen(
                                rootInActiveWindow = rootInActiveWindow,
                                windows = windows,
                                allowedPackages = launcherPkgs,
                            )
                        }
                        if (hit) {
                            triggerCalmUninstallEscape(now, fromSettings = isSettingsPkg, launcherPkgs = launcherPkgs)
                            return
                        }
                    }
                }
            }
        }

        if (!sessionActive) return

        if (container.blockingController.isPhoneInCallOrRinging()) {
            cancelPendingCurtainHome()
            container.blockingController.dismissOverlayImmediate()
            return
        }

        val prefs = container.preferencesStore.current()
        val sessionStrict = prefs.strictModeEnabled || (container.sessionCoordinator.state.value.record?.strictLocked == true)

        if ((isWindowState || isWindowsChanged) &&
            sessionStrict &&
            prefs.powerMenuGuardInStrictMode
        ) {
            val className = event.className?.toString().orEmpty()
            val isPowerHit = (isWindowState && isPowerMenuWindow(pkg, className)) ||
                (isWindowsChanged && (pkg == "com.android.systemui" || pkg == "android") &&
                    SettingsTamperDetector.isPowerMenuDialogVisible(rootInActiveWindow, windows))

            if (isPowerHit && now - lastPowerMenuDismissAtMs > POWER_DISMISS_COOLDOWN_MS) {
                lastPowerMenuDismissAtMs = now
                var lockedNow = false
                if (prefs.lockScreenOnTamperInStrictMode) {
                    if (cachedPowerManager?.isInteractive == true && now - lastPowerLockAtMs > POWER_LOCK_COOLDOWN_MS) {
                        lastPowerLockAtMs = now
                        lockedNow = DeviceAdminHelper.lockDeviceNowIfActive(this)
                    }
                }
                if (!lockedNow) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
                return
            }
        }

        if (isWindowState &&
            sessionStrict &&
            prefs.notificationShadeGuardInStrictMode
        ) {
            val className = event.className?.toString().orEmpty()
            if (isNotificationShadeWindow(pkg, className) && cachedKeyguardManager?.isKeyguardLocked != true) {
                if (now - lastShadeDismissAtMs > SHADE_DISMISS_COOLDOWN_MS) {
                    lastShadeDismissAtMs = now
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                    } else {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                    }
                    return
                }
            }
        }

        val guardTamper = sessionStrict || prefs.blockSettingsInStrictMode
        if (guardTamper && isSettingsPkg) {
            if (isWindowState || now - lastTamperScanAtMs > TAMPER_SCAN_THROTTLE_MS) {
                lastTamperScanAtMs = now
                val isFullSettingsBlock = sessionStrict && prefs.blockSettingsInStrictMode
                val isFocusLockTamper = isFullSettingsBlock ||
                    SettingsTamperDetector.isFocusLockTamperScreen(
                        rootInActiveWindow = rootInActiveWindow,
                        windows = windows,
                        allowedPackages = BlockDecisionEngine.SETTINGS_PACKAGES,
                        isDeviceAdminActive = isDeviceAdminActiveCached(),
                    )

                if (isFocusLockTamper) {
                    val ss = AppStringsProvider.get(this, prefs.language).session
                    shieldOverlay?.show(
                        title = ss.guardSessionActive,
                        subtitle = ss.guardSettingsSub,
                        durationMs = 800L,
                    )
                    ejectHomeThrottled(now)
                    container.blockingController.forceBlockRedirect(pkg, DetectionSource.ACCESSIBILITY)
                    return
                }
            }
        }

        if (!isWindowState) return

        container.blockingController.onForegroundPackageDetected(
            packageName = pkg,
            source = DetectionSource.ACCESSIBILITY,
            onBeforeBlockRedirect = { ejectHomeThrottled(System.currentTimeMillis()) },
            onScheduleHomeEject = {
                cancelPendingCurtainHome()
                val task = Runnable {
                    pendingCurtainHomeRunnable = null
                    if (isScreenInteractive && container.sessionCoordinator.isSessionActive()) {
                        val launcherPkgs = container.systemPackagesResolver.launcherPackages()
                        if (!isCurrentlyOnLauncher(launcherPkgs)) {
                            if (!ejectHomeThrottled(System.currentTimeMillis())) {
                                launchHomeIntentFallback()
                            }
                        }
                        container.blockingController.markCurtainHomeExecuted()
                    }
                }
                pendingCurtainHomeRunnable = task
                mainHandler.postDelayed(task, CURTAIN_HOME_DELAY_MS)
            },
            onCancelHomeEject = { cancelPendingCurtainHome() },
            onImmediateGoHome = {
                val launcherPkgs = container.systemPackagesResolver.launcherPackages()
                if (!isCurrentlyOnLauncher(launcherPkgs)) {
                    val ok = performGlobalAction(GLOBAL_ACTION_HOME)
                    if (!ok) {
                        launchHomeIntentFallback()
                    } else {
                        mainHandler.postDelayed({
                            if (isScreenInteractive && !isCurrentlyOnLauncher(launcherPkgs)) {
                                launchHomeIntentFallback()
                            }
                        }, 60L)
                    }
                }
            },
        )
    }

    private fun triggerCalmUninstallEscape(
        now: Long,
        fromSettings: Boolean,
        launcherPkgs: Set<String>,
    ) {
        val lang = (application as? FocusLockApp)?.container?.preferencesStore?.current()?.language ?: AppLanguage.SYSTEM
        val ss = AppStringsProvider.get(this, lang).session

        if (fromSettings) {
            if (now - lastSettingsEscapeAtMs <= SETTINGS_ESCAPE_COOLDOWN_MS) return
            lastSettingsEscapeAtMs = now
            shieldOverlay?.show(
                title = ss.guardUninstallActive,
                subtitle = ss.guardClosingSub,
                durationMs = SETTINGS_OVERLAY_MS,
            )
            cancelPendingUninstallRunnables()
            performGlobalAction(GLOBAL_ACTION_BACK)
            val homeTask = Runnable {
                lastHomeEjectAtMs = System.currentTimeMillis()
                performGlobalAction(GLOBAL_ACTION_HOME)
                launchHomeIntentFallback()
            }
            pendingHomeRunnable = homeTask
            mainHandler.postDelayed(homeTask, UNINSTALL_HOME_DELAY_MS)
            scheduleVerifyClosed(attempt = 0, fromSettings = true, launcherPkgs = launcherPkgs, delayMs = 150L)
        } else {
            lastLauncherEscapeAtMs = now
            shieldOverlay?.show(
                title = ss.guardUninstallActive,
                subtitle = ss.guardClosingSub,
                durationMs = LAUNCHER_OVERLAY_MS,
            )
            cancelPendingUninstallRunnables()
            performGlobalAction(GLOBAL_ACTION_BACK)
            scheduleVerifyClosed(attempt = 0, fromSettings = false, launcherPkgs = launcherPkgs, delayMs = 180L)
        }
    }

    private fun scheduleVerifyClosed(
        attempt: Int,
        fromSettings: Boolean,
        launcherPkgs: Set<String>,
        delayMs: Long,
    ) {
        val verifyTask = Runnable {
            val stillVisible = if (fromSettings) {
                SettingsTamperDetector.isFocusLockUninstallProtectionScreen(
                    rootInActiveWindow = rootInActiveWindow,
                    windows = windows,
                    allowedPackages = BlockDecisionEngine.SETTINGS_PACKAGES,
                    isDeviceAdminActive = isDeviceAdminActiveCached(),
                )
            } else {
                SettingsTamperDetector.isLauncherUninstallConfirmationScreen(
                    rootInActiveWindow = rootInActiveWindow,
                    windows = windows,
                    allowedPackages = launcherPkgs,
                )
            }

            if (stillVisible && attempt < MAX_VERIFY_ATTEMPTS) {
                if (fromSettings) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    if (attempt == 0) launchHomeIntentFallback()
                } else {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    if (attempt >= 1) performGlobalAction(GLOBAL_ACTION_HOME)
                }
                scheduleVerifyClosed(attempt + 1, fromSettings, launcherPkgs, 110L)
                return@Runnable
            }

            mainHandler.postDelayed({ shieldOverlay?.hide() }, 180L)
        }
        pendingVerifyRunnable = verifyTask
        mainHandler.postDelayed(verifyTask, delayMs)
    }

    private fun launchHomeIntentFallback() {
        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP,
                )
            }
            startActivity(homeIntent)
        }
    }

    private fun cancelPendingCurtainHome() {
        pendingCurtainHomeRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingCurtainHomeRunnable = null
    }

    private fun cancelPendingUninstallRunnables() {
        cancelPendingCurtainHome()
        pendingHomeRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingVerifyRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingHomeRunnable = null
        pendingVerifyRunnable = null
    }

    private fun isCurrentlyOnLauncher(launcherPkgs: Set<String>): Boolean {
        val activePkg = rootInActiveWindow?.packageName?.toString()?.trim() ?: return false
        return activePkg in launcherPkgs
    }

    private fun ejectHomeThrottled(now: Long): Boolean {
        if (now - lastHomeEjectAtMs > HOME_EJECT_COOLDOWN_MS) {
            lastHomeEjectAtMs = now
            val ok = performGlobalAction(GLOBAL_ACTION_HOME)
            if (!ok) launchHomeIntentFallback()
            return true
        }
        return false
    }

    private fun isPowerMenuWindow(pkg: String, className: String): Boolean {
        val isSystemUi = pkg == "com.android.systemui" ||
            pkg == "android" ||
            pkg.contains("powermenu", ignoreCase = true)
        if (!isSystemUi) return false
        return className.contains("GlobalActions", ignoreCase = true) ||
            className.contains("PowerMenu", ignoreCase = true) ||
            className.contains("Shutdown", ignoreCase = true) ||
            className.contains("PowerOff", ignoreCase = true)
    }

    private fun isNotificationShadeWindow(pkg: String, className: String): Boolean {
        if (pkg != "com.android.systemui") return false
        if (className.contains("Volume", ignoreCase = true) ||
            className.contains("Keyguard", ignoreCase = true) ||
            className.contains("GlobalActions", ignoreCase = true)
        ) {
            return false
        }
        return className.contains("NotificationShade", ignoreCase = true) ||
            className.contains("NotificationPanel", ignoreCase = true) ||
            className.contains("ControlCenter", ignoreCase = true) ||
            className.contains("QuickSettings", ignoreCase = true) ||
            className.contains("StatusBarWindow", ignoreCase = true) ||
            className.contains("QSPanel", ignoreCase = true)
    }

    override fun onInterrupt() {
        cancelPendingUninstallRunnables()
        shieldOverlay?.hide()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        handleDisconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        screenReceiver?.let { runCatching { unregisterReceiver(it) } }
        screenReceiver = null
        shieldOverlay?.hide()
        shieldOverlay = null
        handleDisconnect()
        super.onDestroy()
    }

    private fun handleDisconnect() {
        cancelPendingUninstallRunnables()
        shieldOverlay?.hide()
        _isConnected.value = false
        val container = (application as? FocusLockApp)?.container ?: return
        container.blockingController.dismissOverlayImmediate()
        container.protectionStatusManager.refresh()
        if (container.sessionCoordinator.isSessionActive()) {
            val remaining = container.sessionCoordinator.state.value.remainingMillis
            SessionServiceBridge(this).start(remaining)
        }
    }

    companion object {
        private const val ADMIN_CACHE_MS = 4_000L
        private const val POWER_DISMISS_COOLDOWN_MS = 60L
        private const val POWER_LOCK_COOLDOWN_MS = 1_200L
        private const val SETTINGS_ESCAPE_COOLDOWN_MS = 350L
        private const val LAUNCHER_ESCAPE_COOLDOWN_MS = 950L
        private const val SETTINGS_OVERLAY_MS = 850L
        private const val LAUNCHER_OVERLAY_MS = 650L
        private const val UNINSTALL_HOME_DELAY_MS = 45L
        private const val MAX_VERIFY_ATTEMPTS = 3
        private const val SHADE_DISMISS_COOLDOWN_MS = 250L
        private const val TAMPER_SCAN_THROTTLE_MS = 160L
        private const val UNINSTALL_CONTENT_SCAN_MS = 180L
        private const val HOME_EJECT_COOLDOWN_MS = 350L
        private const val CURTAIN_HOME_DELAY_MS = 180L

        @Volatile
        var lastConnectedElapsedMs: Long = 0L
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
