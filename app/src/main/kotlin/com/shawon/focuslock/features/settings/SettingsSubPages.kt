package com.shawon.focuslock.features.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.admin.DeviceAdminHelper
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusListRow
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSegmentedControl
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.SettingInfoIconButton
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.permissions.OemGuidance
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.ProtectionHealth
import com.shawon.focuslock.domain.model.RoutineMissedPolicy
import com.shawon.focuslock.domain.model.ThemeMode
import com.shawon.focuslock.domain.model.UserPreferences
import com.shawon.focuslock.session.CommitmentLockState
import com.shawon.focuslock.session.UninstallLockManager
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val GITHUB_RELEASES_URL =
    "https://github.com/sahown07082006-dev/FocusLock/releases/latest"

@Composable
fun ProtectionSettingsPage(
    context: Context,
    health: ProtectionHealth,
    adminActive: Boolean,
    oemGuidance: OemGuidance,
    onAdminDeactivated: () -> Unit,
    onRefreshHealth: () -> Unit,
    onShowOemGuide: () -> Unit,
) {
    val tour = LocalTourController.current
    LaunchedEffect(Unit) {
        UninstallLockManager.getLockUntilWallMs(context)
    }
    val lockUntilMs by UninstallLockManager.lockUntilWallMs.collectAsState()
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pendingLockMinutes by remember { mutableStateOf<Int?>(null) }
    var showDeviceAdminDialog by remember { mutableStateOf(false) }
    var adminPromptNotice by remember { mutableStateOf<String?>(null) }

    val uninstallLocked = lockUntilMs > nowTick
    val lockRemainingMs = (lockUntilMs - nowTick).coerceAtLeast(0L)
    val unlockUntilLabel = remember(lockUntilMs, uninstallLocked) {
        if (!uninstallLocked) ""
        else SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(lockUntilMs))
    }

    LaunchedEffect(uninstallLocked) {
        if (uninstallLocked) {
            while (UninstallLockManager.isLocked(context)) {
                nowTick = System.currentTimeMillis()
                delay(30_000L)
            }
            nowTick = System.currentTimeMillis()
        }
    }

    val lockOptions = listOf(60 to "1h", 360 to "6h", 1440 to "1d", 4320 to "3d", 10080 to "7d", 21600 to "15d")

    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        FocusCard(padding = FocusSpacing.lg) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = health.headline,
                    style = MaterialTheme.typography.titleMedium,
                    color = FocusTheme.palette.textPrimary,
                )
                StatusPill(
                    label = if (health.status.isFullyProtected) "Healthy" else "Attention",
                    tint = if (health.status.isFullyProtected) FocusTheme.palette.success else FocusTheme.palette.warning,
                    background = if (health.status.isFullyProtected) FocusTheme.palette.successSoft else FocusTheme.palette.warningSoft,
                    icon = if (health.status.isFullyProtected) AppIcons.ShieldCheck else AppIcons.Warning,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = health.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = FocusTheme.palette.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            SecondaryActionButton(
                text = "Refresh status",
                icon = AppIcons.Refresh,
                onClick = onRefreshHealth,
            )
        }

        FocusCard(padding = FocusSpacing.lg) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Uninstall lock",
                            style = MaterialTheme.typography.titleMedium,
                            color = FocusTheme.palette.textPrimary,
                        )
                        SettingInfoIconButton(
                            onClick = { tour?.showExplanation("uninstall_lock") },
                            contentDescriptionText = "About Uninstall lock",
                        )
                    }
                    Text(
                        text = if (uninstallLocked) {
                            "${TimeUtils.formatDurationMillisShort(lockRemainingMs)} left • Until $unlockUntilLabel"
                        } else {
                            "Locks screen on FocusLock uninstall or admin-disable pages."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uninstallLocked) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
                    )
                }
                StatusPill(
                    label = if (uninstallLocked) "Locked" else "Off",
                    tint = if (uninstallLocked) FocusTheme.palette.accent else FocusTheme.palette.textMuted,
                    background = if (uninstallLocked) FocusTheme.palette.accentSoft else FocusTheme.palette.surfaceElevated,
                    icon = if (uninstallLocked) AppIcons.Lock else null,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                lockOptions.forEach { (minutes, label) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(FocusRadius.sm))
                            .background(FocusTheme.palette.surfaceElevated)
                            .clickable { pendingLockMinutes = minutes }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (uninstallLocked) "+$label" else label,
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (!adminActive || !health.accessibilityEnabled) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Enable Accessibility & Device Admin below for screen auto-lock.",
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.warning,
                )
            }
        }

        FocusCard(padding = 0.dp) {
            SettingsStatusRow(
                label = "Accessibility service",
                active = health.accessibilityEnabled,
                onInfoClick = { tour?.showExplanation("perm_accessibility") },
            ) {
                PermissionManager.openAccessibilitySettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = "Display over apps",
                active = health.overlayGranted,
                onInfoClick = { tour?.showExplanation("perm_overlay") },
            ) {
                PermissionManager.openOverlaySettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = "Usage Access",
                active = health.usageAccessGranted,
                onInfoClick = { tour?.showExplanation("perm_usage") },
            ) {
                PermissionManager.openUsageAccessSettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = "Notifications",
                active = health.notificationsGranted,
                onInfoClick = { tour?.showExplanation("perm_notifications") },
            ) {
                PermissionManager.openNotificationSettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = "Exact alarms",
                active = health.exactAlarmGranted,
                onInfoClick = { tour?.showExplanation("perm_exact_alarms") },
            ) {
                PermissionManager.openExactAlarmSettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            if (adminActive && uninstallLocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FocusSpacing.lg, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Device Admin",
                            style = MaterialTheme.typography.bodyLarge,
                            color = FocusTheme.palette.textPrimary,
                        )
                        SettingInfoIconButton(
                            onClick = { tour?.showExplanation("perm_device_admin") },
                            contentDescriptionText = "About Device Admin",
                        )
                    }
                    StatusPill(
                        label = "Locked",
                        tint = FocusTheme.palette.accent,
                        background = FocusTheme.palette.accentSoft,
                        icon = AppIcons.Lock,
                    )
                }
            } else {
                SettingsStatusRow(
                    label = "Device Admin",
                    active = adminActive,
                    onInfoClick = { tour?.showExplanation("perm_device_admin") },
                ) {
                    if (adminActive) {
                        DeviceAdminHelper.deactivate(context)
                        onAdminDeactivated()
                        onRefreshHealth()
                    } else {
                        adminPromptNotice = null
                        showDeviceAdminDialog = true
                    }
                }
            }
        }

        SecondaryActionButton(
            text = "Battery guide (${oemGuidance.manufacturerName})",
            icon = AppIcons.Info,
            onClick = onShowOemGuide,
        )
    }

    if (showDeviceAdminDialog) {
        AlertDialog(
            onDismissRequest = { showDeviceAdminDialog = false },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Text(
                    text = "Enable Device Admin",
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Blocks direct uninstall and lets FocusLock lock the screen when tamper pages open.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                    Text(
                        text = "If blocked on a sideloaded APK: open App Info > More > Allow restricted settings, then enable FocusLock under Device admin apps in Security settings.",
                        style = MaterialTheme.typography.labelSmall,
                        color = FocusTheme.palette.textMuted,
                    )
                    if (!adminPromptNotice.isNullOrBlank()) {
                        Text(
                            text = adminPromptNotice.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.warning,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    PrimaryActionButton(
                        text = "Open Security settings",
                        icon = AppIcons.ShieldCheck,
                        onClick = {
                            showDeviceAdminDialog = false
                            PermissionManager.openSecuritySettings(context)
                        },
                    )
                    SecondaryActionButton(
                        text = "Try system prompt",
                        onClick = {
                            val launched = DeviceAdminHelper.requestActivation(context)
                            if (launched) {
                                showDeviceAdminDialog = false
                            } else {
                                adminPromptNotice = "Direct prompt is unavailable on this device. Use Security settings above."
                            }
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeviceAdminDialog = false
                    PermissionManager.openAppInfoSettings(context)
                }) {
                    Text("App Info", color = FocusTheme.palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeviceAdminDialog = false }) {
                    Text("Close", color = FocusTheme.palette.textSecondary)
                }
            },
        )
    }

    val confirmMinutes = pendingLockMinutes
    if (confirmMinutes != null) {
        AlertDialog(
            onDismissRequest = { pendingLockMinutes = null },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Text(
                    text = if (uninstallLocked) "Extend uninstall lock?" else "Enable uninstall lock?",
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                Text(
                    text = if (uninstallLocked) {
                        "Adds ${TimeUtils.formatDurationMinutes(confirmMinutes)} to your current uninstall lock. This cannot be ended early."
                    } else {
                        "For ${TimeUtils.formatDurationMinutes(confirmMinutes)}, FocusLock cannot be disabled or uninstalled from Settings. This lock cannot be ended early."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    UninstallLockManager.lockForMinutes(context, confirmMinutes)
                    nowTick = System.currentTimeMillis()
                    pendingLockMinutes = null
                }) {
                    Text("Lock", color = FocusTheme.palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLockMinutes = null }) {
                    Text("Cancel", color = FocusTheme.palette.textSecondary)
                }
            },
        )
    }
}

@Composable
fun StrictModeSettingsPage(
    prefs: UserPreferences,
    lockState: CommitmentLockState = CommitmentLockState(),
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
    onStealthModeChanged: () -> Unit,
) {
    val tour = LocalTourController.current
    val strictLocked = lockState.isStrictModeLocked

    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        if (strictLocked) {
            FocusCard(
                padding = 12.dp,
                containerColor = FocusTheme.palette.accentSoft,
                strokeColor = FocusTheme.palette.accent.copy(alpha = 0.35f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "One-way lock active",
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                    StatusPill(
                        label = "Stricter only",
                        tint = FocusTheme.palette.accent,
                        background = FocusTheme.palette.surface,
                        icon = AppIcons.Lock,
                    )
                }
            }
        }

        FocusCard(padding = 0.dp) {
            SettingsToggleRow(
                label = "Lock emergency exit",
                checked = prefs.strictModeEnabled,
                enabled = !(strictLocked && prefs.strictModeEnabled),
                onInfoClick = { tour?.showExplanation("strict_emergency_exit") },
            ) { checked ->
                if (!strictLocked || checked) {
                    onUpdatePrefs { it.copy(strictModeEnabled = checked) }
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsToggleRow(
                label = "Settings & uninstall guard",
                checked = prefs.blockSettingsInStrictMode,
                enabled = !(strictLocked && prefs.blockSettingsInStrictMode),
                onInfoClick = { tour?.showExplanation("strict_settings_guard") },
            ) { checked ->
                if (!strictLocked || checked) {
                    onUpdatePrefs { it.copy(blockSettingsInStrictMode = checked) }
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsToggleRow(
                label = "Notification shade guard",
                checked = prefs.notificationShadeGuardInStrictMode,
                enabled = !(strictLocked && prefs.notificationShadeGuardInStrictMode),
                onInfoClick = { tour?.showExplanation("strict_shade_guard") },
            ) { checked ->
                if (!strictLocked || checked) {
                    onUpdatePrefs { it.copy(notificationShadeGuardInStrictMode = checked) }
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsToggleRow(
                label = "Power-menu back guard",
                checked = prefs.powerMenuGuardInStrictMode,
                enabled = !(strictLocked && prefs.powerMenuGuardInStrictMode),
                onInfoClick = { tour?.showExplanation("strict_power_back") },
            ) { checked ->
                if (!strictLocked || checked) {
                    onUpdatePrefs { it.copy(powerMenuGuardInStrictMode = checked) }
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsToggleRow(
                label = "Lock screen on power menu",
                checked = prefs.lockScreenOnTamperInStrictMode,
                enabled = !(strictLocked && prefs.lockScreenOnTamperInStrictMode),
                onInfoClick = { tour?.showExplanation("strict_power_lock") },
            ) { checked ->
                if (!strictLocked || checked) {
                    onUpdatePrefs { it.copy(lockScreenOnTamperInStrictMode = checked) }
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsToggleRow(
                label = "Accessibility-only mode",
                checked = prefs.stealthModeNoFgs,
                enabled = !strictLocked,
                onInfoClick = { tour?.showExplanation("strict_stealth_mode") },
            ) { checked ->
                if (!strictLocked) {
                    onUpdatePrefs { it.copy(stealthModeNoFgs = checked) }
                    onStealthModeChanged()
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsToggleRow(
                label = "Usage Access fallback",
                checked = prefs.usageFallbackEnabled,
                enabled = !(strictLocked && prefs.usageFallbackEnabled),
                onInfoClick = { tour?.showExplanation("strict_usage_fallback") },
            ) { checked ->
                if (!strictLocked || checked) {
                    onUpdatePrefs { it.copy(usageFallbackEnabled = checked) }
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStepperRow(
                label = "Exit breathing pause",
                value = "${prefs.exitCooldownSeconds}s",
                minusEnabled = !strictLocked,
                plusEnabled = true,
                onInfoClick = { tour?.showExplanation("strict_exit_cooldown") },
                onMinus = {
                    if (!strictLocked) {
                        onUpdatePrefs { it.copy(exitCooldownSeconds = (it.exitCooldownSeconds - 5).coerceAtLeast(0)) }
                    }
                },
                onPlus = {
                    onUpdatePrefs { it.copy(exitCooldownSeconds = (it.exitCooldownSeconds + 5).coerceAtMost(60)) }
                },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsExpandableInfo(
                title = "Limits & behavior",
                body = "Strict Mode locks emergency exit and guards App Info, Accessibility, Device Admin, and Power menu during active sessions. Tap (ⓘ) beside any row for exact requirements and OEM limits.",
            )
        }
    }
}

@Composable
fun FocusSettingsPage(
    prefs: UserPreferences,
    lockState: CommitmentLockState = CommitmentLockState(),
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
    onEditEssentials: () -> Unit,
) {
    val tour = LocalTourController.current
    val essentialLocked = lockState.isEssentialExpansionLocked

    FocusCard(padding = 0.dp) {
        FocusListRow(
            title = "Essential apps",
            icon = AppIcons.Grid,
            onClick = onEditEssentials,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingInfoIconButton(
                        onClick = { tour?.showExplanation("focus_essential_apps") },
                        contentDescriptionText = "About Essential apps",
                    )
                    if (essentialLocked) {
                        StatusPill(
                            label = "${prefs.allowedPackages.size} • Locked",
                            tint = FocusTheme.palette.accent,
                            background = FocusTheme.palette.accentSoft,
                            icon = AppIcons.Lock,
                        )
                    } else {
                        Text(
                            text = "${prefs.allowedPackages.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = FocusTheme.palette.textMuted,
                    )
                }
            },
        )
        FocusDivider(horizontalPadding = FocusSpacing.lg)
        SettingsStepperRow(
            label = "Default session",
            value = "${prefs.defaultDurationMinutes}m",
            onInfoClick = { tour?.showExplanation("focus_default_duration") },
            onMinus = { onUpdatePrefs { it.copy(defaultDurationMinutes = (it.defaultDurationMinutes - 5).coerceAtLeast(5)) } },
            onPlus = { onUpdatePrefs { it.copy(defaultDurationMinutes = (it.defaultDurationMinutes + 5).coerceAtMost(180)) } },
        )
        FocusDivider(horizontalPadding = FocusSpacing.lg)
        SettingsStepperRow(
            label = "Daily focus goal",
            value = "${prefs.dailyGoalMinutes}m",
            onInfoClick = { tour?.showExplanation("focus_daily_goal") },
            onMinus = { onUpdatePrefs { it.copy(dailyGoalMinutes = (it.dailyGoalMinutes - 15).coerceAtLeast(15)) } },
            onPlus = { onUpdatePrefs { it.copy(dailyGoalMinutes = (it.dailyGoalMinutes + 15).coerceAtMost(480)) } },
        )
        FocusDivider(horizontalPadding = FocusSpacing.lg)
        SettingsStepperRow(
            label = "Daily extensions",
            value = "${prefs.dailyExtensionLimit}",
            minusEnabled = true,
            plusEnabled = !essentialLocked,
            onInfoClick = { tour?.showExplanation("focus_daily_extensions") },
            onMinus = { onUpdatePrefs { it.copy(dailyExtensionLimit = (it.dailyExtensionLimit - 1).coerceAtLeast(0)) } },
            onPlus = {
                if (!essentialLocked) {
                    onUpdatePrefs { it.copy(dailyExtensionLimit = (it.dailyExtensionLimit + 1).coerceAtMost(6)) }
                }
            },
        )
    }
}

@Composable
fun RoutinesSettingsPage(
    prefs: UserPreferences,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
) {
    val tour = LocalTourController.current
    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Missed routine behavior",
                style = MaterialTheme.typography.labelMedium,
                color = FocusTheme.palette.textMuted,
            )
            SettingInfoIconButton(
                onClick = { tour?.showExplanation("routine_missed_policy") },
                contentDescriptionText = "About missed routine behavior",
            )
        }
        FocusCard(padding = 0.dp) {
            RoutineMissedPolicy.entries.forEachIndexed { idx, policy ->
                val selected = prefs.routineMissedPolicy == policy
                FocusListRow(
                    title = policy.label,
                    onClick = { onUpdatePrefs { it.copy(routineMissedPolicy = policy) } },
                    trailing = if (selected) {
                        {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = "Selected",
                                tint = FocusTheme.palette.accent,
                            )
                        }
                    } else {
                        null
                    },
                )
                if (idx < RoutineMissedPolicy.entries.lastIndex) {
                    FocusDivider(horizontalPadding = FocusSpacing.lg)
                }
            }
        }
    }
}

@Composable
fun AppearanceSettingsPage(
    prefs: UserPreferences,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
) {
    val tour = LocalTourController.current
    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Theme",
                style = MaterialTheme.typography.labelMedium,
                color = FocusTheme.palette.textMuted,
            )
            SettingInfoIconButton(
                onClick = { tour?.showExplanation("appearance_theme") },
                contentDescriptionText = "About Theme",
            )
        }
        FocusSegmentedControl(
            options = ThemeMode.entries.map {
                it.name.lowercase().replaceFirstChar { ch -> ch.uppercase() }
            },
            selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode).coerceAtLeast(0),
            onSelected = { idx ->
                val mode = ThemeMode.entries.getOrElse(idx) { ThemeMode.DARK }
                onUpdatePrefs { it.copy(themeMode = mode) }
            },
        )
        FocusCard(padding = 0.dp) {
            SettingsToggleRow(
                label = "Haptic feedback",
                checked = prefs.hapticsEnabled,
                onInfoClick = { tour?.showExplanation("appearance_haptics") },
            ) { checked ->
                onUpdatePrefs { it.copy(hapticsEnabled = checked) }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsToggleRow(
                label = "Smooth animations",
                checked = prefs.animationsEnabled,
                onInfoClick = { tour?.showExplanation("appearance_animations") },
            ) { checked ->
                onUpdatePrefs { it.copy(animationsEnabled = checked) }
            }
        }
    }
}

@Composable
fun PrivacyDataSettingsPage(
    backupStatus: Pair<String, Boolean>?,
    dataLocked: Boolean = false,
    onCopyBackup: () -> Unit,
    onOpenRestore: () -> Unit,
    onRestartOnboarding: () -> Unit,
    onOpenDeleteConfirm: () -> Unit,
) {
    val tour = LocalTourController.current
    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        Text(
            text = "Stored locally. No accounts, analytics, or ads.",
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )
        FocusCard(padding = 0.dp) {
            FocusListRow(
                title = "Copy backup JSON",
                onClick = onCopyBackup,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingInfoIconButton(
                            onClick = { tour?.showExplanation("privacy_backup_copy") },
                            contentDescriptionText = "About Copy backup JSON",
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = FocusTheme.palette.textMuted,
                        )
                    }
                },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            FocusListRow(
                title = "Restore backup JSON",
                onClick = onOpenRestore,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingInfoIconButton(
                            onClick = { tour?.showExplanation("privacy_backup_restore") },
                            contentDescriptionText = "About Restore backup JSON",
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = FocusTheme.palette.textMuted,
                        )
                    }
                },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            FocusListRow(
                title = "Review onboarding",
                onClick = onRestartOnboarding,
                trailing = {
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = FocusTheme.palette.textMuted,
                    )
                },
            )
        }
        backupStatus?.let { (msg, ok) ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelMedium,
                color = if (ok) FocusTheme.palette.success else FocusTheme.palette.danger,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SecondaryActionButton(
                text = if (dataLocked) "Delete local data (Locked)" else "Delete all local data",
                icon = if (dataLocked) AppIcons.Lock else null,
                enabled = !dataLocked,
                contentColor = if (dataLocked) FocusTheme.palette.textMuted else FocusTheme.palette.danger,
                onClick = onOpenDeleteConfirm,
                modifier = Modifier.weight(1f),
            )
            SettingInfoIconButton(
                onClick = { tour?.showExplanation("privacy_delete_data") },
                contentDescriptionText = "About Delete all local data",
            )
        }
    }
}

@Composable
fun AboutSettingsPage() {
    val context = LocalContext.current
    val tour = LocalTourController.current

    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        FocusCard(padding = FocusSpacing.lg) {
            Text(
                text = "FocusLock",
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Version 1.0 • com.shawon.focuslock",
                style = MaterialTheme.typography.bodyMedium,
                color = FocusTheme.palette.textSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "100% offline • No INTERNET permission • Local-only blocking.",
                style = MaterialTheme.typography.labelSmall,
                color = FocusTheme.palette.textMuted,
            )
        }

        FocusCard(padding = 0.dp) {
            FocusListRow(
                title = "Check for updates",
                icon = AppIcons.Refresh,
                onClick = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_RELEASES_URL)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingInfoIconButton(
                            onClick = { tour?.showExplanation("about_check_updates") },
                            contentDescriptionText = "About Check for updates",
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = FocusTheme.palette.textMuted,
                        )
                    }
                },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            FocusListRow(
                title = "Replay welcome tour",
                icon = AppIcons.Help,
                onClick = { tour?.startTour(TourId.INTRO) },
                trailing = {
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = null,
                        tint = FocusTheme.palette.textMuted,
                    )
                },
            )
        }
    }
}
