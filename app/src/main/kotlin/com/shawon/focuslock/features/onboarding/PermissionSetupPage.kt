package com.shawon.focuslock.features.onboarding

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.admin.DeviceAdminHelper
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SectionHeader
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.SettingInfoIconButton
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.permissions.OemGuidanceProvider
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.permissions.RestrictedGuideTarget
import com.shawon.focuslock.core.permissions.RestrictedPermissionGuideSheet
import com.shawon.focuslock.domain.model.ProtectionHealth

@Composable
fun PermissionSetupPage(
    health: ProtectionHealth,
    onRequestNotifications: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenExactAlarm: () -> Unit,
    onOpenBatteryOptimization: () -> Unit = {},
) {
    val context = LocalContext.current
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val ob = strings.onboarding
    val st = strings.settings
    val isBn = strings.isBangla
    var showAdminDialog by remember { mutableStateOf(false) }
    var adminNotice by remember { mutableStateOf<String?>(null) }
    var guideTarget by remember { mutableStateOf<RestrictedGuideTarget?>(null) }
    val accInSettings = remember(health) { PermissionManager.isAccessibilityEnabledInSettings(context) }
    val oemName = remember { OemGuidanceProvider.getGuidance().manufacturerName }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(ob.permsTitle, style = MaterialTheme.typography.headlineMedium, color = FocusTheme.palette.textPrimary)
        Text(ob.permsSub, style = MaterialTheme.typography.bodyMedium, color = FocusTheme.palette.textSecondary)
        Spacer(Modifier.height(4.dp))

        SectionHeader(title = if (isBn) "১. আবশ্যক অনুমতি" else "1. ESSENTIAL")
        PermissionSetupCard(
            title = ob.permAccTitle,
            badge = ob.badgeRecommended,
            granted = health.accessibilityEnabled,
            note = ob.permAccNote,
            actionLabel = ob.permAccAction,
            onInfoClick = { tour?.showExplanation("perm_accessibility") },
            onClick = {
                if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) || (accInSettings && !health.accessibilityEnabled)) {
                    guideTarget = RestrictedGuideTarget.ACCESSIBILITY
                } else {
                    onOpenAccessibility()
                }
            },
            modifier = Modifier.tourTarget(tour, "perm_accessibility"),
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !health.accessibilityEnabled) {
            FocusCard(
                padding = 12.dp,
                containerColor = FocusTheme.palette.warningSoft,
                strokeColor = FocusTheme.palette.warning.copy(alpha = 0.38f),
            ) {
                Text(
                    text = if (isBn) "Android 13+ সাইডলোড টিপস" else "Android 13+ sideload tip",
                    style = MaterialTheme.typography.labelLarge,
                    color = FocusTheme.palette.warning,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isBn) {
                        "১. আগে একবার Accessibility চালুর চেষ্টা করে 'Restricted setting' পপআপ আনুন।\n২. তারপর App Info → ⋮ মেনু → Allow restricted settings অন করুন।\n৩. ফিরে এসে FocusLock চালু করুন।"
                    } else {
                        "1. Try toggling Accessibility ON once so Android shows 'Restricted setting'.\n2. Open App Info → ⋮ menu → Allow restricted settings.\n3. Return and enable FocusLock."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryActionButton(
                        text = if (isBn) "ধাপভিত্তিক গাইড" else "Step guide",
                        onClick = { guideTarget = RestrictedGuideTarget.ACCESSIBILITY },
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryActionButton(
                        text = st.appInfoAction,
                        onClick = { PermissionManager.openAppInfoSettings(context) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        PermissionSetupCard(
            title = ob.permNotifTitle,
            badge = ob.badgeRecommended,
            granted = health.notificationsGranted,
            note = ob.permNotifNote,
            actionLabel = ob.permNotifAction,
            onInfoClick = { tour?.showExplanation("perm_notifications") },
            onClick = onRequestNotifications,
            modifier = Modifier.tourTarget(tour, "perm_notifications"),
        )

        Spacer(Modifier.height(6.dp))
        SectionHeader(title = if (isBn) "২. ঐচ্ছিক ও অতিরিক্ত সুরক্ষা" else "2. OPTIONAL & ADVANCED")
        Column(
            modifier = Modifier.fillMaxWidth().tourTarget(tour, "perm_optional_group"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PermissionSetupCard(
                title = ob.permOverlayTitle,
                badge = ob.badgeOptional,
                granted = health.overlayGranted,
                note = ob.permOverlayNote,
                actionLabel = ob.permOverlayAction,
                onInfoClick = { tour?.showExplanation("perm_overlay") },
                onClick = onOpenOverlay,
            )

            PermissionSetupCard(
                title = st.permDeviceAdmin,
                badge = if (isBn) "কঠোর মোড / আনইনস্টল লক" else "For Strict Mode / Uninstall Lock",
                granted = health.deviceAdminActive,
                note = st.enableAdminBody,
                actionLabel = st.enableAdminTitle,
                onInfoClick = { tour?.showExplanation("perm_device_admin") },
                onClick = {
                    adminNotice = null
                    showAdminDialog = true
                },
            )

            PermissionSetupCard(
                title = if (isBn) "ব্যাটারি অপটিমাইজেশন ($oemName)" else "Battery unrestricted ($oemName)",
                badge = ob.badgeRecommended,
                granted = health.batteryOptimizedIgnored,
                note = if (isBn) {
                    "ব্যাকগ্রাউন্ডে যেন FocusLock বা অ্যাক্সেসিবিলিটি বন্ধ না হয়, সেজন্য Unrestricted করুন।"
                } else {
                    "Prevents aggressive battery savers from stopping sessions or Accessibility."
                },
                actionLabel = if (isBn) "ব্যাটারি সেটিংস খুলুন" else "Open Battery Settings",
                onInfoClick = null,
                onClick = onOpenBatteryOptimization,
            )

            if (PermissionManager.isRestrictiveOem()) {
                FocusCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "অটো-স্টার্ট ($oemName)" else "Autostart ($oemName)",
                                style = MaterialTheme.typography.titleMedium,
                                color = FocusTheme.palette.textPrimary,
                            )
                            Text(
                                text = ob.badgeRecommended,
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
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isBn) {
                            "ফোন যেন ব্যাকগ্রাউন্ডে Accessibility ও FocusLock থামিয়ে না দেয়, সেজন্য Autostart চালু রাখুন।"
                        } else {
                            "Enable Autostart so your phone does not pause Accessibility or FocusLock in the background."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    SecondaryActionButton(
                        text = if (isBn) "অটো-স্টার্ট সেটিংস খুলুন" else "Open Autostart Settings",
                        onClick = { PermissionManager.openOemAutostartSettings(context) },
                    )
                }
            }

            PermissionSetupCard(
                title = ob.permUsageTitle,
                badge = ob.badgeOptional,
                granted = health.usageAccessGranted,
                note = ob.permUsageNote,
                actionLabel = ob.permUsageAction,
                onInfoClick = { tour?.showExplanation("perm_usage") },
                onClick = onOpenUsageAccess,
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PermissionSetupCard(
                    title = ob.permAlarmTitle,
                    badge = ob.badgeOptional,
                    granted = health.exactAlarmGranted,
                    note = ob.permAlarmNote,
                    actionLabel = ob.permAlarmAction,
                    onInfoClick = { tour?.showExplanation("perm_exact_alarms") },
                    onClick = onOpenExactAlarm,
                )
            }
        }
        Spacer(Modifier.height(FocusSpacing.xs))
    }

    if (showAdminDialog) {
        AlertDialog(
            onDismissRequest = { showAdminDialog = false },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = { Text(st.enableAdminTitle, style = MaterialTheme.typography.titleLarge, color = FocusTheme.palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(st.enableAdminBody, style = MaterialTheme.typography.bodyMedium, color = FocusTheme.palette.textSecondary)
                    Text(st.enableAdminSideloadHint, style = MaterialTheme.typography.labelSmall, color = FocusTheme.palette.textMuted)
                    if (!adminNotice.isNullOrBlank()) {
                        Text(adminNotice.orEmpty(), style = MaterialTheme.typography.labelSmall, color = FocusTheme.palette.warning)
                    }
                    Spacer(Modifier.height(2.dp))
                    PrimaryActionButton(
                        text = st.openSecuritySettings,
                        icon = AppIcons.ShieldCheck,
                        onClick = {
                            showAdminDialog = false
                            PermissionManager.openSecuritySettings(context)
                        },
                    )
                    SecondaryActionButton(
                        text = st.trySystemPrompt,
                        onClick = {
                            if (DeviceAdminHelper.requestActivation(context)) {
                                showAdminDialog = false
                            } else {
                                adminNotice = st.adminPromptUnavailable
                            }
                        },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        SecondaryActionButton(
                            text = if (isBn) "সাইডলোড গাইড দেখুন" else "Restricted settings guide",
                            onClick = {
                                showAdminDialog = false
                                guideTarget = RestrictedGuideTarget.DEVICE_ADMIN
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAdminDialog = false
                    PermissionManager.openAppInfoSettings(context)
                }) { Text(st.appInfoAction, color = FocusTheme.palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showAdminDialog = false }) { Text(strings.common.close, color = FocusTheme.palette.textSecondary) }
            },
        )
    }

    guideTarget?.let { target ->
        RestrictedPermissionGuideSheet(
            target = target,
            isDisconnected = target == RestrictedGuideTarget.ACCESSIBILITY && accInSettings && !health.accessibilityEnabled,
            onOpenTargetSettings = {
                when (target) {
                    RestrictedGuideTarget.ACCESSIBILITY -> onOpenAccessibility()
                    RestrictedGuideTarget.OVERLAY -> onOpenOverlay()
                    RestrictedGuideTarget.DEVICE_ADMIN -> PermissionManager.openSecuritySettings(context)
                }
            },
            onDismiss = { guideTarget = null },
        )
    }
}

@Composable
private fun PermissionSetupCard(
    title: String,
    badge: String,
    granted: Boolean,
    note: String,
    actionLabel: String,
    onInfoClick: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = FocusTheme.strings
    FocusCard(padding = 14.dp, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = FocusTheme.palette.textPrimary)
                Text(badge, style = MaterialTheme.typography.labelSmall, color = FocusTheme.palette.textMuted)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onInfoClick != null) {
                    SettingInfoIconButton(
                        onClick = onInfoClick,
                        contentDescriptionText = String.format(strings.onboarding.aboutPermCdFmt, title),
                    )
                }
                StatusPill(
                    label = if (granted) strings.common.enabled else strings.common.off,
                    tint = if (granted) FocusTheme.palette.success else FocusTheme.palette.textMuted,
                    background = if (granted) FocusTheme.palette.successSoft else FocusTheme.palette.surfaceElevated,
                    icon = if (granted) AppIcons.Check else null,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(note, style = MaterialTheme.typography.bodyMedium, color = FocusTheme.palette.textSecondary)
        if (!granted) {
            Spacer(Modifier.height(10.dp))
            SecondaryActionButton(text = actionLabel, onClick = onClick)
        }
    }
}
