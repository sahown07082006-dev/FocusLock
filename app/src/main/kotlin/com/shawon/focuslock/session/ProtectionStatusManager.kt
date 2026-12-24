package com.shawon.focuslock.session

import android.content.Context
import com.shawon.focuslock.blocking.FocusAccessibilityService
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.domain.model.ProtectionHealth
import com.shawon.focuslock.domain.model.ProtectionStatus
import com.shawon.focuslock.services.FocusForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ProtectionStatusManager(
    private val context: Context,
    private val isSessionActive: () -> Boolean,
    private val isRecoveryRequired: () -> Boolean,
    private val isStealthModeEnabled: () -> Boolean = { false },
) {
    private val _health = MutableStateFlow(ProtectionHealth())
    val health: StateFlow<ProtectionHealth> = _health.asStateFlow()

    fun refresh(): ProtectionHealth {
        val accInSettings = PermissionManager.isAccessibilityEnabledInSettings(context)
        val accConnected = FocusAccessibilityService.isConnected.value
        val accessibilityLive = accInSettings && accConnected
        val overlayGranted = PermissionManager.isOverlayGranted(context)
        val usageGranted = PermissionManager.isUsageAccessGranted(context)
        val notificationsGranted = PermissionManager.isNotificationGranted(context)
        val exactAlarmGranted = PermissionManager.isExactAlarmGranted(context)
        val serviceRunning = FocusForegroundService.isRunning.value
        val sessionActive = isSessionActive()
        val needsRecovery = isRecoveryRequired()
        val stealthMode = isStealthModeEnabled()

        val status: ProtectionStatus
        val headline: String
        val detail: String

        when {
            needsRecovery -> {
                status = ProtectionStatus.SESSION_RECOVERY_REQUIRED
                headline = "Recovery required"
                detail = "A previous session was interrupted. Resume or finish it to clear state."
            }
            !accessibilityLive && !usageGranted -> {
                status = ProtectionStatus.ACCESSIBILITY_DISABLED
                headline = "Protection disabled"
                detail = if (accInSettings && !accConnected) {
                    "Accessibility is toggled on but disconnected. Re-toggle it in Settings."
                } else {
                    "Enable Accessibility service so FocusLock can detect distracting apps."
                }
            }
            !accessibilityLive && usageGranted -> {
                status = ProtectionStatus.LIMITED_PROTECTION
                headline = "Limited protection"
                detail = "Using Usage Access fallback. Enable Accessibility for instant blocking."
            }
            sessionActive && !serviceRunning && !stealthMode -> {
                status = ProtectionStatus.SERVICE_NOT_RUNNING
                headline = "Service stopped"
                detail = "Timer is tracked, but the background service is not running."
            }
            !overlayGranted -> {
                status = ProtectionStatus.OVERLAY_PERMISSION_MISSING
                headline = "Limited protection"
                detail = "Overlay permission is off. Blocking uses screen redirects only."
            }
            !notificationsGranted && !stealthMode -> {
                status = ProtectionStatus.LIMITED_PROTECTION
                headline = "Limited protection"
                detail = "Notifications are off, so countdown and watchdog alerts cannot display."
            }
            else -> {
                status = ProtectionStatus.FULL_PROTECTION
                headline = when {
                    sessionActive && stealthMode -> "Protected (Accessibility-only)"
                    sessionActive -> "Protection active"
                    else -> "Ready to protect"
                }
                detail = if (stealthMode) {
                    "Accessibility live without Active-apps foreground service."
                } else {
                    "Accessibility live, overlay ready, and notifications enabled."
                }
            }
        }

        val snapshot = ProtectionHealth(
            status = status,
            accessibilityEnabled = accessibilityLive,
            overlayGranted = overlayGranted,
            usageAccessGranted = usageGranted,
            notificationsGranted = notificationsGranted,
            exactAlarmGranted = exactAlarmGranted,
            serviceRunning = serviceRunning,
            headline = headline,
            detail = detail,
        )
        _health.value = snapshot
        return snapshot
    }
}
