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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.SettingInfoIconButton
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.domain.model.ProtectionHealth

@Composable
fun PermissionSetupPage(
    health: ProtectionHealth,
    onRequestNotifications: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenExactAlarm: () -> Unit,
) {
    val tour = LocalTourController.current
    val ob = FocusTheme.strings.onboarding

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = ob.permsTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = FocusTheme.palette.textPrimary,
        )
        Text(
            text = ob.permsSub,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )
        Spacer(Modifier.height(4.dp))

        PermissionSetupCard(
            title = ob.permAccTitle,
            badge = ob.badgeRecommended,
            granted = health.accessibilityEnabled,
            note = ob.permAccNote,
            actionLabel = ob.permAccAction,
            onInfoClick = { tour?.showExplanation("perm_accessibility") },
            onClick = onOpenAccessibility,
            modifier = Modifier.tourTarget(tour, "perm_accessibility"),
        )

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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .tourTarget(tour, "perm_optional_group"),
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
}

@Composable
private fun PermissionSetupCard(
    title: String,
    badge: String,
    granted: Boolean,
    note: String,
    actionLabel: String,
    onInfoClick: () -> Unit,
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = FocusTheme.palette.textPrimary,
                )
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.textMuted,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingInfoIconButton(
                    onClick = onInfoClick,
                    contentDescriptionText = String.format(strings.onboarding.aboutPermCdFmt, title),
                )
                StatusPill(
                    label = if (granted) strings.common.enabled else strings.common.off,
                    tint = if (granted) FocusTheme.palette.success else FocusTheme.palette.textMuted,
                    background = if (granted) FocusTheme.palette.successSoft else FocusTheme.palette.surfaceElevated,
                    icon = if (granted) AppIcons.Check else null,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = note,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )
        if (!granted) {
            Spacer(Modifier.height(10.dp))
            SecondaryActionButton(text = actionLabel, onClick = onClick)
        }
    }
}
