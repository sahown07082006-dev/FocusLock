package com.shawon.focuslock.session

import android.content.Context
import com.shawon.focuslock.admin.DeviceAdminHelper
import com.shawon.focuslock.blocking.FocusAccessibilityService
import com.shawon.focuslock.core.i18n.ProtectionStrings
import com.shawon.focuslock.core.i18n.ProtectionStringsEn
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
    private val stringsProvider: () -> ProtectionStrings = { ProtectionStringsEn },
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
        val deviceAdminActive = DeviceAdminHelper.isAdminActive(context)
        val batteryIgnored = PermissionManager.isIgnoringBatteryOptimizations(context)
        val sessionActive = isSessionActive()
        val needsRecovery = isRecoveryRequired()
        val stealthMode = isStealthModeEnabled()
        val ps = stringsProvider()

        val status: ProtectionStatus
        val headline: String
        val detail: String

        when {
            needsRecovery -> {
                status = ProtectionStatus.SESSION_RECOVERY_REQUIRED
                headline = ps.recoveryHeadline
                detail = ps.recoveryDetail
            }
            !accessibilityLive && !usageGranted -> {
                status = ProtectionStatus.ACCESSIBILITY_DISABLED
                headline = ps.disabledHeadline
                detail = if (accInSettings && !accConnected) {
                    ps.disabledDisconnectedDetail
                } else {
                    ps.disabledMissingDetail
                }
            }
            !accessibilityLive && usageGranted -> {
                status = ProtectionStatus.LIMITED_PROTECTION
                headline = ps.limitedHeadline
                detail = ps.limitedUsageDetail
            }
            sessionActive && !serviceRunning && !stealthMode -> {
                status = ProtectionStatus.SERVICE_NOT_RUNNING
                headline = ps.serviceStoppedHeadline
                detail = ps.serviceStoppedDetail
            }
            !overlayGranted -> {
                status = ProtectionStatus.OVERLAY_PERMISSION_MISSING
                headline = ps.limitedHeadline
                detail = ps.limitedOverlayDetail
            }
            !notificationsGranted && !stealthMode -> {
                status = ProtectionStatus.LIMITED_PROTECTION
                headline = ps.limitedHeadline
                detail = ps.limitedNotificationDetail
            }
            else -> {
                status = ProtectionStatus.FULL_PROTECTION
                headline = when {
                    sessionActive && stealthMode -> ps.activeStealthHeadline
                    sessionActive -> ps.activeHeadline
                    else -> ps.readyHeadline
                }
                detail = if (stealthMode) {
                    ps.activeStealthDetail
                } else {
                    ps.fullDetail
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
            deviceAdminActive = deviceAdminActive,
            batteryOptimizedIgnored = batteryIgnored,
            headline = headline,
            detail = detail,
        )
        _health.value = snapshot
        return snapshot
    }
}
