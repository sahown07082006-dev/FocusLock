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
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.admin.DeviceAdminHelper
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

    private var cachedPowerManager: PowerManager? = null
    private var cachedKeyguardManager: KeyguardManager? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var shieldOverlay: UninstallShieldOverlay? = null

    @Volatile
    private var isScreenInteractive: Boolean = true

    private var lastPowerMenuDismissAtMs: Long = 0L
    private var lastPowerLockAtMs: Long = 0L
    private var lastShadeDismissAtMs: Long = 0L
    private var lastTamperScanAtMs: Long = 0L
    private var lastUninstallScanAtMs: Long = 0L
    private var lastUninstallLockAtMs: Long = 0L
    private var lastHomeEjectAtMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        cachedPowerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        cachedKeyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        isScreenInteractive = cachedPowerManager?.isInteractive ?: true
        shieldOverlay = UninstallShieldOverlay(this)
        registerScreenReceiver()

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
                    }
                    Intent.ACTION_SCREEN_ON -> isScreenInteractive = true
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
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
            val isLauncherEvent = (isWindowState || isWindowsChanged) &&
                !isSettingsPkg &&
                pkg in container.systemPackagesResolver.launcherPackages()

            if (isSettingsPkg || isLauncherEvent) {
                if (cachedKeyguardManager?.isKeyguardLocked != true) {
                    val shouldScan = isWindowState ||
                        isWindowsChanged ||
                        (isSettingsPkg && now - lastUninstallScanAtMs > TAMPER_SCAN_THROTTLE_MS)

                    if (shouldScan) {
                        lastUninstallScanAtMs = now
                        val hit = if (isSettingsPkg) {
                            SettingsTamperDetector.isFocusLockUninstallProtectionScreen(rootInActiveWindow, windows)
                        } else {
                            SettingsTamperDetector.isLauncherUninstallConfirmationScreen(rootInActiveWindow, windows)
                        }
                        if (hit) {
                            triggerLoopFreeUninstallLock(now, fromSettings = isSettingsPkg)
                            return
                        }
                    }
                }
            }
        }

        if (!sessionActive) return

        if (container.blockingController.isPhoneInCallOrRinging()) {
            container.blockingController.dismissOverlay()
            return
        }

        val prefs = container.preferencesStore.current()

        // 1. Power-Menu Guard (active session only)
        if ((isWindowState || isWindowsChanged) &&
            prefs.strictModeEnabled &&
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
            prefs.strictModeEnabled &&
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
        val guardTamper = prefs.strictModeEnabled || prefs.blockSettingsInStrictMode
        if (guardTamper && isSettingsPkg) {
            if (isWindowState || now - lastTamperScanAtMs > TAMPER_SCAN_THROTTLE_MS) {
                lastTamperScanAtMs = now
                val isFullSettingsBlock = prefs.strictModeEnabled && prefs.blockSettingsInStrictMode
                val isFocusLockTamper = isFullSettingsBlock ||
                    SettingsTamperDetector.isFocusLockTamperScreen(rootInActiveWindow, windows)

                if (isFocusLockTamper) {
                    shieldOverlay?.show(
                        title = "Session Active",
                        subtitle = "Settings guard is active.",
                        durationMs = 700L,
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
        )
    }

    private fun triggerLoopFreeUninstallLock(now: Long, fromSettings: Boolean) {
        shieldOverlay?.show(
            title = "Uninstall Lock Active",
            subtitle = "Securing screen...",
            durationMs = 950L,
        )

        if (now - lastUninstallLockAtMs <= UNINSTALL_LOCK_COOLDOWN_MS) return
        lastUninstallLockAtMs = now

        cancelPendingUninstallRunnables()
        performGlobalAction(GLOBAL_ACTION_BACK)

        val homeTask = Runnable {
            lastHomeEjectAtMs = System.currentTimeMillis()
            performGlobalAction(GLOBAL_ACTION_HOME)
            if (fromSettings) {
                launchHomeIntentFallback()
            }
        }
        pendingHomeRunnable = homeTask
        mainHandler.postDelayed(homeTask, UNINSTALL_HOME_DELAY_MS)

        scheduleLockWhenHomeSettled(attempt = 0, fromSettings = fromSettings, delayMs = UNINSTALL_LOCK_VERIFY_DELAY_MS)
    }

    private fun scheduleLockWhenHomeSettled(attempt: Int, fromSettings: Boolean, delayMs: Long) {
        val verifyTask = Runnable {
            val activePkg = rootInActiveWindow?.packageName?.toString()?.trim()
            val stillInSettings = activePkg != null && activePkg in BlockDecisionEngine.SETTINGS_PACKAGES

            if (stillInSettings && attempt < MAX_HOME_SETTLE_ATTEMPTS) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                if (fromSettings) {
                    launchHomeIntentFallback()
                }
                scheduleLockWhenHomeSettled(attempt + 1, fromSettings, UNINSTALL_LOCK_RETRY_STEP_MS)
                return@Runnable
            }

            if (cachedPowerManager?.isInteractive == true &&
                cachedKeyguardManager?.isKeyguardLocked != true &&
                UninstallLockManager.isLocked(this)
            ) {
                val locked = DeviceAdminHelper.lockDeviceNowIfActive(this)
                if (locked) {
                    mainHandler.postDelayed({ shieldOverlay?.hide() }, 250L)
                }
            }
        }
        pendingLockVerifyRunnable = verifyTask
        mainHandler.postDelayed(verifyTask, delayMs)
    }

    private fun launchHomeIntentFallback() {
        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            startActivity(homeIntent)
        }
    }

    private fun cancelPendingUninstallRunnables() {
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
        container.blockingController.dismissOverlay()
        container.protectionStatusManager.refresh()
        if (container.sessionCoordinator.isSessionActive()) {
            val remaining = container.sessionCoordinator.state.value.remainingMillis
            SessionServiceBridge(this).start(remaining)
        }
    }

    companion object {
        private const val POWER_DISMISS_COOLDOWN_MS = 60L
        private const val POWER_LOCK_COOLDOWN_MS = 1_200L
        private const val UNINSTALL_LOCK_COOLDOWN_MS = 2_500L
        private const val UNINSTALL_HOME_DELAY_MS = 50L
        private const val UNINSTALL_LOCK_VERIFY_DELAY_MS = 220L
        private const val UNINSTALL_LOCK_RETRY_STEP_MS = 85L
        private const val MAX_HOME_SETTLE_ATTEMPTS = 2
        private const val SHADE_DISMISS_COOLDOWN_MS = 250L
        private const val TAMPER_SCAN_THROTTLE_MS = 100L
        private const val HOME_EJECT_COOLDOWN_MS = 350L

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
