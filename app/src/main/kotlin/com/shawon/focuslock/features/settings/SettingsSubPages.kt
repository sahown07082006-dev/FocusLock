package com.shawon.focuslock.features.settings

import android.content.Context
import android.os.Build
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
import com.shawon.focuslock.core.designsystem.SectionHeader
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.SettingInfoIconButton
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.permissions.OemGuidance
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.permissions.RestrictedGuideTarget
import com.shawon.focuslock.core.permissions.RestrictedPermissionGuideSheet
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.core.share.CommunityLinks
import com.shawon.focuslock.core.update.AppUpdater
import com.shawon.focuslock.domain.model.ProtectionHealth
import com.shawon.focuslock.domain.model.RoutineMissedPolicy
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.ThemeMode
import com.shawon.focuslock.domain.model.UserPreferences
import com.shawon.focuslock.session.CommitmentLockState
import com.shawon.focuslock.session.UninstallLockManager
import kotlinx.coroutines.delay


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
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
    val st = strings.settings
    val c = strings.common
    LaunchedEffect(Unit) {
        UninstallLockManager.getLockUntilWallMs(context)
    }
    val lockUntilMs by UninstallLockManager.lockUntilWallMs.collectAsState()
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pendingLockMinutes by remember { mutableStateOf<Int?>(null) }
    var showDeviceAdminDialog by remember { mutableStateOf(false) }
    var adminPromptNotice by remember { mutableStateOf<String?>(null) }
    var guideTarget by remember { mutableStateOf<RestrictedGuideTarget?>(null) }
    var showDeactivateAdminConfirm by remember { mutableStateOf(false) }
    val accInSettings = remember(health) { PermissionManager.isAccessibilityEnabledInSettings(context) }

    val uninstallLocked = lockUntilMs > nowTick
    val lockRemainingMs = (lockUntilMs - nowTick).coerceAtLeast(0L)
    val unlockUntilLabel = remember(lockUntilMs, uninstallLocked, strings.isBangla) {
        if (!uninstallLocked) ""
        else TimeUtils.formatDateWithAsciiDigits(lockUntilMs, "MMM d, h:mm a", strings.isBangla)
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

    val lockOptions = listOf(60, 360, 1440, 4320, 10080, 21600)

    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        FocusCard(
            padding = FocusSpacing.lg,
            hero = true,
            modifier = Modifier.tourTarget(tour, "prot_health_card"),
        ) {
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
                    label = if (health.status.isFullyProtected) st.healthyBadge else st.attentionBadge,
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
                text = st.refreshStatus,
                icon = AppIcons.Refresh,
                onClick = onRefreshHealth,
            )
        }

        FocusCard(
            padding = FocusSpacing.lg,
            accentEdgeColor = if (uninstallLocked) FocusTheme.palette.accent else null,
            modifier = Modifier.tourTarget(tour, "prot_uninstall_lock"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = st.uninstallLockTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = FocusTheme.palette.textPrimary,
                        )
                        SettingInfoIconButton(
                            onClick = { tour?.showExplanation("uninstall_lock") },
                            contentDescriptionText = st.aboutUninstallLockCd,
                        )
                    }
                    Text(
                        text = if (uninstallLocked) {
                            String.format(st.uninstallLockLeftFmt, TimeUtils.formatDurationMillisShort(lockRemainingMs, strings.time), unlockUntilLabel)
                        } else {
                            st.uninstallLockDesc
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uninstallLocked) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
                    )
                }
                StatusPill(
                    label = if (uninstallLocked) c.locked else c.off,
                    tint = if (uninstallLocked) FocusTheme.palette.accent else FocusTheme.palette.textMuted,
                    background = if (uninstallLocked) FocusTheme.palette.accentSoft else FocusTheme.palette.surfaceElevated,
                    icon = if (uninstallLocked) AppIcons.Lock else null,
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lockOptions.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { minutes ->
                            val label = TimeUtils.formatDurationMinutes(minutes, strings.time)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(FocusRadius.sm))
                                    .background(FocusTheme.palette.surfaceElevated)
                                    .clickable { pendingLockMinutes = minutes }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (uninstallLocked) "+$label" else label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FocusTheme.palette.textPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            if (!adminActive || !health.accessibilityEnabled) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = st.enableAccAdminHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.warning,
                )
            }
        }

        FocusCard(
            padding = 0.dp,
            modifier = Modifier.tourTarget(tour, "prot_permissions_list"),
        ) {
            SettingsStatusRow(
                label = st.permAcc,
                active = health.accessibilityEnabled,
                onInfoClick = { tour?.showExplanation("perm_accessibility") },
            ) {
                if (!health.accessibilityEnabled &&
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || accInSettings)
                ) {
                    guideTarget = RestrictedGuideTarget.ACCESSIBILITY
                } else {
                    PermissionManager.openAccessibilitySettings(context)
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = st.permOverlay,
                active = health.overlayGranted,
                onInfoClick = { tour?.showExplanation("perm_overlay") },
            ) {
                PermissionManager.openOverlaySettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = st.permUsage,
                active = health.usageAccessGranted,
                onInfoClick = { tour?.showExplanation("perm_usage") },
            ) {
                PermissionManager.openUsageAccessSettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = st.permNotifications,
                active = health.notificationsGranted,
                onInfoClick = { tour?.showExplanation("perm_notifications") },
            ) {
                PermissionManager.openNotificationSettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = st.permExactAlarms,
                active = health.exactAlarmGranted,
                onInfoClick = { tour?.showExplanation("perm_exact_alarms") },
            ) {
                PermissionManager.openExactAlarmSettings(context)
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStatusRow(
                label = if (isBn) "ব্যাটারি আনরেস্ট্রিক্টেড" else "Battery unrestricted",
                active = health.batteryOptimizedIgnored,
            ) {
                PermissionManager.openBatteryOptimizationSettings(context)
            }
            if (PermissionManager.isRestrictiveOem()) {
                FocusDivider(horizontalPadding = FocusSpacing.lg)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { PermissionManager.openOemAutostartSettings(context) }
                        .padding(horizontal = FocusSpacing.lg, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "অটো-স্টার্ট (${oemGuidance.manufacturerName})" else "Autostart (${oemGuidance.manufacturerName})",
                            style = MaterialTheme.typography.bodyLarge,
                            color = FocusTheme.palette.textPrimary,
                        )
                        Text(
                            text = if (isBn) "ব্যাকগ্রাউন্ডে বন্ধ হওয়া ঠেকাতে চালু রাখুন" else "Keep ON so phone won't kill FocusLock",
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.textMuted,
                        )
                    }
                    StatusPill(
                        label = if (isBn) "খুলুন" else "Open",
                        tint = FocusTheme.palette.accent,
                        background = FocusTheme.palette.accentSoft,
                    )
                }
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
                            text = st.permDeviceAdmin,
                            style = MaterialTheme.typography.bodyLarge,
                            color = FocusTheme.palette.textPrimary,
                        )
                        SettingInfoIconButton(
                            onClick = { tour?.showExplanation("perm_device_admin") },
                            contentDescriptionText = st.aboutDeviceAdminCd,
                        )
                    }
                    StatusPill(
                        label = c.locked,
                        tint = FocusTheme.palette.accent,
                        background = FocusTheme.palette.accentSoft,
                        icon = AppIcons.Lock,
                    )
                }
            } else {
                SettingsStatusRow(
                    label = st.permDeviceAdmin,
                    active = adminActive,
                    onInfoClick = { tour?.showExplanation("perm_device_admin") },
                ) {
                    if (adminActive) {
                        showDeactivateAdminConfirm = true
                    } else {
                        adminPromptNotice = null
                        showDeviceAdminDialog = true
                    }
                }
            }
        }

        SecondaryActionButton(
            text = String.format(st.batteryGuideFmt, oemGuidance.manufacturerName),
            icon = AppIcons.Info,
            onClick = onShowOemGuide,
            modifier = Modifier.tourTarget(tour, "prot_battery_guide"),
        )
    }

    if (showDeviceAdminDialog) {
        AlertDialog(
            onDismissRequest = { showDeviceAdminDialog = false },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Text(
                    text = st.enableAdminTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = st.enableAdminBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                    Text(
                        text = st.enableAdminSideloadHint,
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
                        text = st.openSecuritySettings,
                        icon = AppIcons.ShieldCheck,
                        onClick = {
                            showDeviceAdminDialog = false
                            PermissionManager.openSecuritySettings(context)
                        },
                    )
                    SecondaryActionButton(
                        text = st.trySystemPrompt,
                        onClick = {
                            val launched = DeviceAdminHelper.requestActivation(context)
                            if (launched) {
                                showDeviceAdminDialog = false
                            } else {
                                adminPromptNotice = st.adminPromptUnavailable
                            }
                        },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        SecondaryActionButton(
                            text = if (isBn) "সাইডলোড গাইড দেখুন" else "Restricted settings guide",
                            onClick = {
                                showDeviceAdminDialog = false
                                guideTarget = RestrictedGuideTarget.DEVICE_ADMIN
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeviceAdminDialog = false
                    PermissionManager.openAppInfoSettings(context)
                }) {
                    Text(st.appInfoAction, color = FocusTheme.palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeviceAdminDialog = false }) {
                    Text(c.close, color = FocusTheme.palette.textSecondary)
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
                    text = if (uninstallLocked) st.extendUninstallTitle else st.enableUninstallTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (uninstallLocked) {
                            String.format(st.extendUninstallBodyFmt, TimeUtils.formatDurationMinutes(confirmMinutes, strings.time))
                        } else {
                            String.format(st.enableUninstallBodyFmt, TimeUtils.formatDurationMinutes(confirmMinutes, strings.time))
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                    if (!health.accessibilityEnabled || !adminActive) {
                        val missing = buildList {
                            if (!health.accessibilityEnabled) add(if (isBn) "অ্যাক্সেসিবিলিটি" else "Accessibility")
                            if (!adminActive) add(if (isBn) "ডিভাইস অ্যাডমিন" else "Device Admin")
                        }.joinToString(" & ")
                        Text(
                            text = if (isBn) {
                                "সতর্কতা: $missing বন্ধ আছে। এগুলো চালু না করা পর্যন্ত স্ক্রিন অটো-লক ও আনইনস্টল শিল্ড কাজ করবে না।"
                            } else {
                                "Warning: $missing is OFF. Screen auto-lock and uninstall protection won't work until enabled."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.warning,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    UninstallLockManager.lockForMinutes(context, confirmMinutes)
                    nowTick = System.currentTimeMillis()
                    pendingLockMinutes = null
                }) {
                    Text(st.lockBtn, color = FocusTheme.palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLockMinutes = null }) {
                    Text(c.cancel, color = FocusTheme.palette.textSecondary)
                }
            },
        )
    }

    if (showDeactivateAdminConfirm) {
        AlertDialog(
            onDismissRequest = { showDeactivateAdminConfirm = false },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Text(
                    text = if (isBn) "ডিভাইস অ্যাডমিন বন্ধ করবেন?" else "Deactivate Device Admin?",
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                Text(
                    text = if (isBn) {
                        "এটি বন্ধ করলে সরাসরি আনইনস্টল প্রতিরোধ ও ট্যাম্পারে স্ক্রিন অটো-লক কাজ করবে না।"
                    } else {
                        "Turning this off disables one-tap uninstall blocking and screen auto-lock on tamper screens."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeactivateAdminConfirm = false
                    DeviceAdminHelper.deactivate(context)
                    onAdminDeactivated()
                    onRefreshHealth()
                }) {
                    Text(if (isBn) "বন্ধ করুন" else "Deactivate", color = FocusTheme.palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateAdminConfirm = false }) {
                    Text(c.cancel, color = FocusTheme.palette.textSecondary)
                }
            },
        )
    }

    guideTarget?.let { target ->
        RestrictedPermissionGuideSheet(
            target = target,
            isDisconnected = target == RestrictedGuideTarget.ACCESSIBILITY && accInSettings && !health.accessibilityEnabled,
            onOpenTargetSettings = {
                when (target) {
                    RestrictedGuideTarget.ACCESSIBILITY -> PermissionManager.openAccessibilitySettings(context)
                    RestrictedGuideTarget.OVERLAY -> PermissionManager.openOverlaySettings(context)
                    RestrictedGuideTarget.DEVICE_ADMIN -> PermissionManager.openSecuritySettings(context)
                }
            },
            onDismiss = { guideTarget = null },
        )
    }
}

@Composable
private fun PrereqHintText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = FocusTheme.palette.warning,
        modifier = Modifier.padding(start = FocusSpacing.lg, end = FocusSpacing.lg, bottom = 8.dp),
    )
}

@Composable
fun StrictModeSettingsPage(
    prefs: UserPreferences,
    lockState: CommitmentLockState = CommitmentLockState(),
    health: ProtectionHealth? = null,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
    onStealthModeChanged: () -> Unit,
) {
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
    val st = strings.settings
    val strictLocked = lockState.isStrictModeLocked
    val accOn = health?.accessibilityEnabled ?: true
    val usageOn = health?.usageAccessGranted ?: true
    val adminOn = health?.deviceAdminActive ?: true

    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        if (strictLocked) {
            FocusCard(
                padding = 12.dp,
                containerColor = FocusTheme.palette.accentSoft,
                strokeColor = FocusTheme.palette.accent.copy(alpha = 0.35f),
                accentEdgeColor = FocusTheme.palette.accent,
                modifier = Modifier.tourTarget(tour, "strict_lock_banner"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = st.oneWayLockActive,
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                    StatusPill(
                        label = st.stricterOnly,
                        tint = FocusTheme.palette.accent,
                        background = FocusTheme.palette.surface,
                        icon = AppIcons.Lock,
                    )
                }
            }
        }

        FocusCard(padding = 0.dp) {
            Column(modifier = Modifier.fillMaxWidth().tourTarget(tour, "strict_row_exit_and_settings")) {
                SettingsToggleRow(
                    label = st.strictEmergencyExit,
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
                    label = st.strictSettingsGuard,
                    checked = prefs.blockSettingsInStrictMode,
                    enabled = !(strictLocked && prefs.blockSettingsInStrictMode),
                    onInfoClick = { tour?.showExplanation("strict_settings_guard") },
                ) { checked ->
                    if (!strictLocked || checked) {
                        onUpdatePrefs { it.copy(blockSettingsInStrictMode = checked) }
                    }
                }
                if (prefs.blockSettingsInStrictMode && !accOn) {
                    PrereqHintText(
                        if (isBn) "কাজ করার জন্য Accessibility চালু করুন।" else "Requires Accessibility to be ON.",
                    )
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            Column(modifier = Modifier.fillMaxWidth().tourTarget(tour, "strict_row_shade_and_power")) {
                SettingsToggleRow(
                    label = st.strictShadeGuard,
                    checked = prefs.notificationShadeGuardInStrictMode,
                    enabled = !(strictLocked && prefs.notificationShadeGuardInStrictMode),
                    onInfoClick = { tour?.showExplanation("strict_shade_guard") },
                ) { checked ->
                    if (!strictLocked || checked) {
                        onUpdatePrefs { it.copy(notificationShadeGuardInStrictMode = checked) }
                    }
                }
                if (prefs.notificationShadeGuardInStrictMode && (!accOn || !prefs.strictModeEnabled)) {
                    PrereqHintText(
                        if (isBn) "প্রয়োজন: Accessibility ও জরুরি প্রস্থান লক (বা পার-সেশন কঠোর লক)।"
                        else "Requires Accessibility & Lock emergency exit (or per-session Strict).",
                    )
                }
                FocusDivider(horizontalPadding = FocusSpacing.lg)
                SettingsToggleRow(
                    label = st.strictPowerBack,
                    checked = prefs.powerMenuGuardInStrictMode,
                    enabled = !(strictLocked && prefs.powerMenuGuardInStrictMode),
                    onInfoClick = { tour?.showExplanation("strict_power_back") },
                ) { checked ->
                    if (!strictLocked || checked) {
                        onUpdatePrefs { it.copy(powerMenuGuardInStrictMode = checked) }
                    }
                }
                if (prefs.powerMenuGuardInStrictMode && (!accOn || !prefs.strictModeEnabled)) {
                    PrereqHintText(
                        if (isBn) "প্রয়োজন: Accessibility ও জরুরি প্রস্থান লক (বা পার-সেশন কঠোর লক)।"
                        else "Requires Accessibility & Lock emergency exit (or per-session Strict).",
                    )
                }
                FocusDivider(horizontalPadding = FocusSpacing.lg)
                SettingsToggleRow(
                    label = st.strictPowerLock,
                    checked = prefs.lockScreenOnTamperInStrictMode,
                    enabled = !(strictLocked && prefs.lockScreenOnTamperInStrictMode),
                    onInfoClick = { tour?.showExplanation("strict_power_lock") },
                ) { checked ->
                    if (!strictLocked || checked) {
                        onUpdatePrefs { it.copy(lockScreenOnTamperInStrictMode = checked) }
                    }
                }
                if (prefs.lockScreenOnTamperInStrictMode && (!adminOn || !prefs.powerMenuGuardInStrictMode || !accOn)) {
                    PrereqHintText(
                        if (isBn) "প্রয়োজন: Device Admin, Accessibility ও পাওয়ার-মেনু ব্যাক গার্ড।"
                        else "Requires Device Admin, Accessibility & Power-menu back guard.",
                    )
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            Column(modifier = Modifier.fillMaxWidth().tourTarget(tour, "strict_row_stealth_and_fallback")) {
                SettingsToggleRow(
                    label = st.strictAccOnly,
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
                    label = st.strictUsageFallback,
                    checked = prefs.usageFallbackEnabled,
                    enabled = !(strictLocked && prefs.usageFallbackEnabled),
                    onInfoClick = { tour?.showExplanation("strict_usage_fallback") },
                ) { checked ->
                    if (!strictLocked || checked) {
                        onUpdatePrefs { it.copy(usageFallbackEnabled = checked) }
                    }
                }
                if (prefs.usageFallbackEnabled && (prefs.stealthModeNoFgs || !usageOn)) {
                    PrereqHintText(
                        when {
                            prefs.stealthModeNoFgs ->
                                if (isBn) "নিষ্ক্রিয়: কেবল অ্যাক্সেসিবিলিটি মোড চালু থাকলে ইউজেস ব্যাকআপ চলে না।"
                                else "Inactive while Accessibility-only mode is ON."
                            else ->
                                if (isBn) "কাজ করার জন্য Usage Access অনুমতি চালু করুন।"
                                else "Requires Usage Access permission to be ON."
                        },
                    )
                }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            Column(modifier = Modifier.fillMaxWidth().tourTarget(tour, "strict_row_cooldown")) {
                SettingsStepperRow(
                    label = st.strictExitPause,
                    value = "${prefs.exitCooldownSeconds}${strings.time.unitSec}",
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
                    title = st.limitsAndBehavior,
                    body = st.strictLimitsBody,
                )
            }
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
    val strings = FocusTheme.strings
    val st = strings.settings
    val essentialLocked = lockState.isEssentialExpansionLocked
    val isBlocklist = prefs.blockingMode == BlockingMode.BLOCKLIST
    val activeSetCount = if (isBlocklist) prefs.blockedPackages.size else prefs.allowedPackages.size

    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        FocusSegmentedControl(
            options = listOf(
                if (strings.isBangla) "অনুমোদিত" else "Allowlist",
                if (strings.isBangla) "ব্লক তালিকা" else "Blocklist",
            ),
            selectedIndex = if (isBlocklist) 1 else 0,
            onSelected = { idx ->
                if (!essentialLocked) {
                    onUpdatePrefs { it.copy(blockingMode = if (idx == 1) BlockingMode.BLOCKLIST else BlockingMode.ALLOWLIST) }
                }
            },
        )
        FocusCard(padding = 0.dp) {
        FocusListRow(
            title = if (isBlocklist) {
                if (strings.isBangla) "ব্লক করা অ্যাপ" else "Blocked apps"
            } else {
                st.essentialApps
            },
            icon = AppIcons.Grid,
            onClick = onEditEssentials,
            modifier = Modifier.tourTarget(tour, "focus_row_essentials"),
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingInfoIconButton(
                        onClick = { tour?.showExplanation("focus_essential_apps") },
                        contentDescriptionText = st.aboutEssentialsCd,
                    )
                    if (essentialLocked) {
                        StatusPill(
                            label = "$activeSetCount • ${strings.common.locked}",
                            tint = FocusTheme.palette.accent,
                            background = FocusTheme.palette.accentSoft,
                            icon = AppIcons.Lock,
                        )
                    } else {
                        Text(
                            text = "$activeSetCount",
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
        Column(modifier = Modifier.fillMaxWidth().tourTarget(tour, "focus_row_defaults")) {
            SettingsStepperRow(
                label = st.defaultSession,
                value = "${prefs.defaultDurationMinutes}${strings.time.unitMin}",
                onInfoClick = { tour?.showExplanation("focus_default_duration") },
                onMinus = { onUpdatePrefs { it.copy(defaultDurationMinutes = (it.defaultDurationMinutes - 5).coerceAtLeast(5)) } },
                onPlus = { onUpdatePrefs { it.copy(defaultDurationMinutes = (it.defaultDurationMinutes + 5).coerceAtMost(180)) } },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsStepperRow(
                label = st.dailyFocusGoal,
                value = "${prefs.dailyGoalMinutes}${strings.time.unitMin}",
                onInfoClick = { tour?.showExplanation("focus_daily_goal") },
                onMinus = { onUpdatePrefs { it.copy(dailyGoalMinutes = (it.dailyGoalMinutes - 15).coerceAtLeast(15)) } },
                onPlus = { onUpdatePrefs { it.copy(dailyGoalMinutes = (it.dailyGoalMinutes + 15).coerceAtMost(480)) } },
            )
        }
        FocusDivider(horizontalPadding = FocusSpacing.lg)
        Column(modifier = Modifier.fillMaxWidth().tourTarget(tour, "focus_row_extensions")) {
            SettingsStepperRow(
                label = st.dailyExtensions,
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
        FocusDivider(horizontalPadding = FocusSpacing.lg)
        SettingsToggleRow(
            label = if (strings.isBangla) "সেশন শেষের শব্দ" else "Completion chime",
            checked = prefs.soundEnabled,
        ) { checked ->
            onUpdatePrefs { it.copy(soundEnabled = checked) }
        }
        }
    }
}

@Composable
fun RoutinesSettingsPage(
    prefs: UserPreferences,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
) {
    val tour = LocalTourController.current
    val st = FocusTheme.strings.settings
    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = st.missedRoutineBehavior,
                style = MaterialTheme.typography.labelMedium,
                color = FocusTheme.palette.textMuted,
            )
            SettingInfoIconButton(
                onClick = { tour?.showExplanation("routine_missed_policy") },
                contentDescriptionText = st.aboutMissedRoutineCd,
            )
        }
        FocusCard(
            padding = 0.dp,
            modifier = Modifier.tourTarget(tour, "routines_pref_missed"),
        ) {
            RoutineMissedPolicy.entries.forEachIndexed { idx, policy ->
                val selected = prefs.routineMissedPolicy == policy
                FocusListRow(
                    title = if (policy == RoutineMissedPolicy.SKIP) st.missedSkip else st.missedResumeWindow,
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
    onResetTours: () -> Unit = {},
) {
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val st = strings.settings
    var toursResetDone by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        Column(
            modifier = Modifier.fillMaxWidth().tourTarget(tour, "appearance_language_group"),
            verticalArrangement = Arrangement.spacedBy(FocusSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = st.languageTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.textMuted,
                )
                SettingInfoIconButton(
                    onClick = { tour?.showExplanation("appearance_language") },
                    contentDescriptionText = st.aboutLanguageCd,
                )
            }
            FocusSegmentedControl(
                options = listOf(st.langSystem, st.langEnglish, "বাংলা"),
                selectedIndex = AppLanguage.entries.indexOf(prefs.language).coerceAtLeast(0),
                onSelected = { idx ->
                    val lang = AppLanguage.entries.getOrElse(idx) { AppLanguage.SYSTEM }
                    onUpdatePrefs { it.copy(language = lang) }
                },
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().tourTarget(tour, "appearance_theme_group"),
            verticalArrangement = Arrangement.spacedBy(FocusSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = st.themeTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.textMuted,
                )
                SettingInfoIconButton(
                    onClick = { tour?.showExplanation("appearance_theme") },
                    contentDescriptionText = st.aboutThemeCd,
                )
            }
            FocusSegmentedControl(
                options = listOf(st.themeDark, st.themeLight, st.themeSystem),
                selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode).coerceAtLeast(0),
                onSelected = { idx ->
                    val mode = ThemeMode.entries.getOrElse(idx) { ThemeMode.DARK }
                    onUpdatePrefs { it.copy(themeMode = mode) }
                },
            )
        }
        FocusCard(
            padding = 0.dp,
            modifier = Modifier.tourTarget(tour, "appearance_motion_group"),
        ) {
            SettingsToggleRow(
                label = st.hapticFeedback,
                checked = prefs.hapticsEnabled,
                onInfoClick = { tour?.showExplanation("appearance_haptics") },
            ) { checked ->
                onUpdatePrefs { it.copy(hapticsEnabled = checked) }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            SettingsToggleRow(
                label = st.smoothAnimations,
                checked = prefs.animationsEnabled,
                onInfoClick = { tour?.showExplanation("appearance_animations") },
            ) { checked ->
                onUpdatePrefs { it.copy(animationsEnabled = checked) }
            }
        }
        FocusCard(padding = 0.dp) {
            SettingsToggleRow(
                label = if (strings.isBangla) "স্ক্রিনে স্বয়ংক্রিয় গাইড" else "Auto-show screen guides",
                checked = prefs.autoToursEnabled,
            ) { checked ->
                onUpdatePrefs { it.copy(autoToursEnabled = checked) }
            }
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            FocusListRow(
                title = if (strings.isBangla) "সব গাইড আবার চালু করুন" else "Reset screen guides",
                icon = AppIcons.Refresh,
                onClick = {
                    onResetTours()
                    toursResetDone = true
                },
                trailing = if (toursResetDone) {
                    {
                        StatusPill(
                            label = if (strings.isBangla) "রিসেট হয়েছে" else "Reset",
                            tint = FocusTheme.palette.success,
                            background = FocusTheme.palette.successSoft,
                            icon = AppIcons.Check,
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
fun PrivacyDataSettingsPage(
    backupStatus: Pair<String, Boolean>?,
    dataLocked: Boolean = false,
    onCopyBackup: () -> Unit,
    onOpenRestore: () -> Unit,
    onSaveBackupFile: (() -> Unit)? = null,
    onLoadBackupFile: (() -> Unit)? = null,
    onRestartOnboarding: () -> Unit,
    onOpenDeleteConfirm: () -> Unit,
) {
    val tour = LocalTourController.current
    val st = FocusTheme.strings.settings
    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        Text(
            text = st.privacyTagline,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )
        SectionHeader(
            title = if (FocusTheme.strings.isBangla) "ব্যাকআপ ও সেটআপ" else "BACKUP & SETUP",
        )
        FocusCard(
            padding = 0.dp,
            modifier = Modifier.tourTarget(tour, "privacy_backup_card"),
        ) {
            FocusListRow(
                title = st.copyBackupJson,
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
                title = st.restoreBackupJson,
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
            if (onSaveBackupFile != null && onLoadBackupFile != null) {
                val isBn = FocusTheme.strings.isBangla
                FocusListRow(
                    title = if (isBn) "ফাইলে ব্যাকআপ সেভ (.json)" else "Save backup file (.json)",
                    onClick = onSaveBackupFile,
                    trailing = {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = FocusTheme.palette.textMuted,
                        )
                    },
                )
                FocusDivider(horizontalPadding = FocusSpacing.lg)
                FocusListRow(
                    title = if (isBn) "ফাইল থেকে রিস্টোর (.json)" else "Restore from file (.json)",
                    onClick = onLoadBackupFile,
                    trailing = {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = FocusTheme.palette.textMuted,
                        )
                    },
                )
                FocusDivider(horizontalPadding = FocusSpacing.lg)
            }
            FocusListRow(
                title = st.reviewOnboarding,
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
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (FocusTheme.strings.isBangla) "সতর্কতা" else "Danger zone",
            style = MaterialTheme.typography.labelMedium,
            color = FocusTheme.palette.danger,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tourTarget(tour, "privacy_delete_btn"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SecondaryActionButton(
                text = if (dataLocked) st.deleteDataLocked else st.deleteAllLocalData,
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
fun AboutSettingsPage(
    prefs: UserPreferences? = null,
    resumeRefreshTick: Int = 0,
    onUpdatePrefs: (((UserPreferences) -> UserPreferences) -> Unit)? = null,
) {
    val context = LocalContext.current
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val st = strings.settings
    var showUpdateDialog by remember { mutableStateOf(false) }
    val versionName = remember { AppUpdater.currentVersionName(context) }

    Column(verticalArrangement = Arrangement.spacedBy(FocusSpacing.md)) {
        FocusCard(
            padding = FocusSpacing.lg,
            modifier = Modifier.tourTarget(tour, "about_info_card"),
        ) {
            Text(
                text = "FocusLock",
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (strings.isBangla) "সংস্করণ $versionName • com.shawon.focuslock" else "Version $versionName • com.shawon.focuslock",
                style = MaterialTheme.typography.bodyMedium,
                color = FocusTheme.palette.textSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = st.aboutOfflineLine,
                style = MaterialTheme.typography.labelSmall,
                color = FocusTheme.palette.textMuted,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (strings.isBangla) {
                    "আপডেট শুধু অফিসিয়াল GitHub Releases থেকে নিন। রিইনস্টলের আগে Privacy & Data থেকে JSON ব্যাকআপ রেখে নিন।"
                } else {
                    "Update only from official GitHub Releases. Save a JSON backup in Privacy & Data before reinstalling."
                },
                style = MaterialTheme.typography.labelSmall,
                color = FocusTheme.palette.textSecondary,
            )
        }

        FocusCard(
            padding = 0.dp,
            modifier = Modifier.tourTarget(tour, "about_actions_card"),
        ) {
            if (prefs != null && onUpdatePrefs != null) {
                SettingsToggleRow(
                    label = if (strings.isBangla) "স্বয়ংক্রিয়ভাবে আপডেট যাচাই" else "Auto-check for updates",
                    checked = prefs.autoUpdateCheckEnabled,
                ) { checked ->
                    onUpdatePrefs { it.copy(autoUpdateCheckEnabled = checked) }
                }
                FocusDivider(horizontalPadding = FocusSpacing.lg)
            }
            FocusListRow(
                title = st.checkForUpdates,
                icon = AppIcons.Refresh,
                onClick = { showUpdateDialog = true },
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
                title = st.replayWelcomeTour,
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

        SectionHeader(
            title = if (strings.isBangla) "কমিউনিটি ও সহায়তা" else "COMMUNITY & SUPPORT",
        )
        FocusCard(padding = 0.dp) {
            FocusListRow(
                title = if (strings.isBangla) "Facebook গ্রুপ" else "Facebook Group",
                icon = AppIcons.Community,
                onClick = { CommunityLinks.openUrl(context, CommunityLinks.FACEBOOK_GROUP) },
                trailing = { Icon(AppIcons.ChevronRight, null, tint = FocusTheme.palette.textMuted) },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            FocusListRow(
                title = if (strings.isBangla) "Facebook পেজ" else "Facebook Page",
                icon = AppIcons.Share,
                onClick = { CommunityLinks.openUrl(context, CommunityLinks.FACEBOOK_PAGE) },
                trailing = { Icon(AppIcons.ChevronRight, null, tint = FocusTheme.palette.textMuted) },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            FocusListRow(
                title = if (strings.isBangla) "Telegram চ্যানেল" else "Telegram Channel",
                subtitle = "@FocusLock786",
                icon = AppIcons.Bell,
                onClick = { CommunityLinks.openUrl(context, CommunityLinks.TELEGRAM_CHANNEL) },
                trailing = { Icon(AppIcons.ChevronRight, null, tint = FocusTheme.palette.textMuted) },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            FocusListRow(
                title = if (strings.isBangla) "Telegram গ্রুপ" else "Telegram Community",
                subtitle = "@FocusLockCommunity",
                icon = AppIcons.Community,
                onClick = { CommunityLinks.openUrl(context, CommunityLinks.TELEGRAM_GROUP) },
                trailing = { Icon(AppIcons.ChevronRight, null, tint = FocusTheme.palette.textMuted) },
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            FocusListRow(
                title = if (strings.isBangla) "বাগ রিপোর্ট (GitHub Issues)" else "Report a bug (GitHub Issues)",
                icon = AppIcons.Info,
                onClick = { CommunityLinks.openUrl(context, CommunityLinks.GITHUB_ISSUES) },
                trailing = { Icon(AppIcons.ChevronRight, null, tint = FocusTheme.palette.textMuted) },
            )
        }

        FocusCard(
            padding = FocusSpacing.lg,
            containerColor = FocusTheme.palette.surfaceElevated,
        ) {
            Text(
                text = if (strings.isBangla) "দ্রুত অ্যাক্সেস (Quick Access)" else "Quick access",
                style = MaterialTheme.typography.titleMedium,
                color = FocusTheme.palette.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (strings.isBangla) {
                    "নোটিফিকেশন প্যানেলের Edit মেনু থেকে FocusLock Quick Tile যোগ করুন, অথবা হোম স্ক্রিনে FocusLock Widget বসিয়ে ১ ট্যাপে সেশন শুরু করুন।"
                } else {
                    "Add the FocusLock Quick Settings tile from your shade's Edit menu, or place the FocusLock Home Screen widget for 1-tap sessions."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = FocusTheme.palette.textSecondary,
            )
        }
    }

    if (showUpdateDialog) {
        InAppUpdateDialog(
            releasesFallbackUrl = GITHUB_RELEASES_URL,
            resumeRefreshTick = resumeRefreshTick,
            onDismiss = { showUpdateDialog = false },
        )
    }
}
