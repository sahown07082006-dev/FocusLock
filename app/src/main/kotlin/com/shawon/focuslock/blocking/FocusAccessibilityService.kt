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
import com.shawon.focuslock.session.SessionServiceBridge
import com.shawon.focuslock.session.UninstallLockManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FocusAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingHomeRunnable: Runnable? = null
    private var pendingLockVerifyRunnable: Runnable? = null
    private var pendingCurtainHomeRunnable: Runnable? = null

    private var cachedPowerManager: PowerManager? = null
    private var cachedKeyguardManager: KeyguardManager? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var shieldOverlay: UninstallShieldOverlay? = null

    @Volatile
    private var isScreenInteractive: Boolean = true

    @Volatile
    private var lastUnlockElapsedMs: Long = 0L

    private var lastPowerMenuDismissAtMs: Long = 0L
    private var lastPowerLockAtMs: Long = 0L
    private var lastShadeDismissAtMs: Long = 0L
    private var lastTamperScanAtMs: Long = 0L
    private var lastUninstallScanAtMs: Long = 0L
    private var lastUninstallEscapeAtMs: Long = 0L
    private var lastUninstallLockAtMs: Long = 0L
    private var lastHomeEjectAtMs: Long = 0L
    private var lockBurstCount: Int = 0
    private var lockBurstWindowStartMs: Long = 0L
    private var lockCircuitBreakerUntilMs: Long = 0L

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
                        shieldOverlay?.hide()
                        cancelPendingCurtainHome()
                        (application as? FocusLockApp)?.container?.blockingController?.dismissOverlayImmediate()
                    }
                    Intent.ACTION_SCREEN_ON -> isScreenInteractive = true
                    Intent.ACTION_USER_PRESENT -> {
                        isScreenInteractive = true
                        lastUnlockElapsedMs = SystemClock.elapsedRealtime()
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

        // 0. Standalone timed Uninstall / Device-Admin / Accessibility / Launcher-Uninstall guard
        if (uninstallLocked) {
            val activeRootPkg = rootInActiveWindow?.packageName?.toString()?.trim()
            if (activeRootPkg != packageName) {
                val launcherPkgs = container.systemPackagesResolver.launcherPackages()
                val isLauncherEvent = (isWindowState || isWindowsChanged) && !isSettingsPkg && pkg in launcherPkgs

                if (isSettingsPkg || isLauncherEvent) {
                    if (cachedKeyguardManager?.isKeyguardLocked != true) {
                        val shouldScan = isWindowState ||
                            isWindowsChanged ||
                            (isSettingsPkg && now - lastUninstallScanAtMs > TAMPER_SCAN_THROTTLE_MS)

                        if (shouldScan) {
                            lastUninstallScanAtMs = now
                            val hit = if (isSettingsPkg) {
                                SettingsTamperDetector.isFocusLockUninstallProtectionScreen(
                                    rootInActiveWindow,
                                    windows,
                                    allowedPackages = BlockDecisionEngine.SETTINGS_PACKAGES,
                                )
                            } else {
                                SettingsTamperDetector.isLauncherUninstallConfirmationScreen(
                                    rootInActiveWindow,
                                    windows,
                                    allowedPackages = launcherPkgs,
                                )
                            }
                            if (hit) {
                                triggerLoopFreeUninstallLock(now, fromSettings = isSettingsPkg)
                                return
                            }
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

        // 1. Power-Menu Guard (active session only)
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

        // 2. Notification Shade Guard (only when unlocked)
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

        // 3. Targeted App Info / Uninstall / Accessibility Guard (active session)
        val guardTamper = prefs.blockSettingsInStrictMode
        if (guardTamper && isSettingsPkg) {
            if (isWindowState || now - lastTamperScanAtMs > TAMPER_SCAN_THROTTLE_MS) {
                lastTamperScanAtMs = now
                val isFullSettingsBlock = sessionStrict && prefs.blockSettingsInStrictMode
                val isFocusLockTamper = isFullSettingsBlock ||
                    SettingsTamperDetector.isFocusLockTamperScreen(rootInActiveWindow, windows)

                if (isFocusLockTamper) {
                    val ss = AppStringsProvider.get(this, prefs.language).session
                    shieldOverlay?.show(
                        title = ss.guardSessionActive,
                        subtitle = ss.guardSettingsSub,
                        durationMs = 900L,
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
                        container.blockingController.markCurtainHomeExecuted()
                        ejectHomeThrottled(System.currentTimeMillis())
                    }
                }
                pendingCurtainHomeRunnable = task
                mainHandler.postDelayed(task, CURTAIN_HOME_DELAY_MS)
            },
            onCancelHomeEject = { cancelPendingCurtainHome() },
            onImmediateGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) },
        )
    }

    /**
     * Zero-gap touch shield + immediate Back/Home + verified tamper exit BEFORE lockNow():
     * - Shield and Back/Home NEVER get blocked by a cooldown, closing rapid-retry exploits.
     * - lockNow() only fires after Settings / Launcher uninstall dialog is confirmed gone,
     *   eliminating unlock re-lock loops.
     */
    private fun triggerLoopFreeUninstallLock(now: Long, fromSettings: Boolean) {

        val ss = AppStringsProvider.get(this, (application as? FocusLockApp)?.container?.preferencesStore?.current()?.language ?: com.shawon.focuslock.domain.model.AppLanguage.SYSTEM).session
        shieldOverlay?.show(
            title = ss.guardUninstallActive,
            subtitle = ss.guardSecuringSub,
            durationMs = OVERLAY_HOLD_MS,
        )

        if (now - lastUninstallEscapeAtMs > ESCAPE_COOLDOWN_MS) {
            lastUninstallEscapeAtMs = now
            performGlobalAction(GLOBAL_ACTION_BACK)

            if (fromSettings) {
                cancelPendingUninstallRunnables()
                val homeTask = Runnable {
                    lastHomeEjectAtMs = System.currentTimeMillis()
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    launchHomeIntentFallback()
                }
                pendingHomeRunnable = homeTask
                mainHandler.postDelayed(homeTask, UNINSTALL_HOME_DELAY_MS)
                scheduleLockWhenSettled(attempt = 0, fromSettings = true, delayMs = UNINSTALL_VERIFY_FIRST_MS)
            } else {
                // Launcher uninstall dialog: Back closes dialog; verify it disappeared before locking
                cancelPendingUninstallRunnables()
                scheduleLockWhenSettled(attempt = 0, fromSettings = false, delayMs = UNINSTALL_VERIFY_FIRST_MS)
            }
        }
    }

    private fun scheduleLockWhenSettled(attempt: Int, fromSettings: Boolean, delayMs: Long) {
        val verifyTask = Runnable {
            val activePkg = rootInActiveWindow?.packageName?.toString()?.trim()
            val launcherPkgs = (application as? FocusLockApp)?.container?.systemPackagesResolver?.launcherPackages().orEmpty()
            val tamperStillVisible = if (fromSettings) {
                SettingsTamperDetector.isFocusLockUninstallProtectionScreen(
                    rootInActiveWindow,
                    windows,
                    allowedPackages = BlockDecisionEngine.SETTINGS_PACKAGES,
                )
            } else {
                SettingsTamperDetector.isLauncherUninstallConfirmationScreen(
                    rootInActiveWindow,
                    windows,
                    allowedPackages = launcherPkgs,
                )
            }
            val stillInGenericSettings = fromSettings && activePkg != null && activePkg in BlockDecisionEngine.SETTINGS_PACKAGES

            if ((tamperStillVisible || (stillInGenericSettings && attempt < 2)) && attempt < MAX_SETTLE_ATTEMPTS) {
                val ss = AppStringsProvider.get(this, (application as? FocusLockApp)?.container?.preferencesStore?.current()?.language ?: com.shawon.focuslock.domain.model.AppLanguage.SYSTEM).session
                shieldOverlay?.show(
                    title = ss.guardUninstallActive,
                    subtitle = ss.guardClosingSub,
                    durationMs = OVERLAY_HOLD_MS,
                )
                if (fromSettings) {
                    if (attempt == 0) performGlobalAction(GLOBAL_ACTION_BACK)
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    if (attempt <= 1) launchHomeIntentFallback()
                } else {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    if (attempt >= 1) performGlobalAction(GLOBAL_ACTION_HOME)
                }
                scheduleLockWhenSettled(attempt + 1, fromSettings, UNINSTALL_VERIFY_STEP_MS)
                return@Runnable
            }

            val nowMs = System.currentTimeMillis()
            val justUnlocked = (SystemClock.elapsedRealtime() - lastUnlockElapsedMs) < UNLOCK_GRACE_MS
            val circuitTripped = nowMs < lockCircuitBreakerUntilMs
            if (!tamperStillVisible &&
                !justUnlocked &&
                !circuitTripped &&
                cachedPowerManager?.isInteractive == true &&
                cachedKeyguardManager?.isKeyguardLocked != true &&
                UninstallLockManager.isLocked(this, nowMs) &&
                nowMs - lastUninstallLockAtMs > LOCK_COOLDOWN_MS
            ) {
                if (nowMs - lockBurstWindowStartMs > LOCK_BURST_WINDOW_MS) {
                    lockBurstWindowStartMs = nowMs
                    lockBurstCount = 0
                }
                lockBurstCount += 1
                if (lockBurstCount > MAX_LOCKS_IN_BURST) {
                    lockCircuitBreakerUntilMs = nowMs + LOCK_CIRCUIT_BREAKER_MS
                } else {
                    lastUninstallLockAtMs = nowMs
                    DeviceAdminHelper.lockDeviceNowIfActive(this)
                }
            }

            // Always hide shield cleanly so user can never be trapped on any OEM
            mainHandler.postDelayed({ shieldOverlay?.hide() }, 240L)
        }
        pendingLockVerifyRunnable = verifyTask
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
        pendingLockVerifyRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingHomeRunnable = null
        pendingLockVerifyRunnable = null
    }

    private fun ejectHomeThrottled(now: Long) {
        if (now - lastHomeEjectAtMs > HOME_EJECT_COOLDOWN_MS) {
            lastHomeEjectAtMs = now
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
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
        private const val POWER_DISMISS_COOLDOWN_MS = 60L
        private const val POWER_LOCK_COOLDOWN_MS = 1_200L
        private const val ESCAPE_COOLDOWN_MS = 200L
        private const val LOCK_COOLDOWN_MS = 8_000L
        private const val LOCK_BURST_WINDOW_MS = 30_000L
        private const val MAX_LOCKS_IN_BURST = 2
        private const val LOCK_CIRCUIT_BREAKER_MS = 25_000L
        private const val UNLOCK_GRACE_MS = 1_800L
        private const val OVERLAY_HOLD_MS = 1_800L
        private const val UNINSTALL_HOME_DELAY_MS = 45L
        private const val UNINSTALL_VERIFY_FIRST_MS = 160L
        private const val UNINSTALL_VERIFY_STEP_MS = 80L
        private const val MAX_SETTLE_ATTEMPTS = 6
        private const val SHADE_DISMISS_COOLDOWN_MS = 250L
        private const val TAMPER_SCAN_THROTTLE_MS = 80L
        private const val HOME_EJECT_COOLDOWN_MS = 350L
        private const val CURTAIN_HOME_DELAY_MS = 180L

        @Volatile
        var lastConnectedElapsedMs: Long = 0L
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
