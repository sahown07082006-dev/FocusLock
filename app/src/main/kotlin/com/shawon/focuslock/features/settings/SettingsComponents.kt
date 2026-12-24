package com.shawon.focuslock.features.settings

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusSwitch
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.SettingInfoIconButton
import com.shawon.focuslock.core.permissions.OemGuidance

@Composable
fun SettingsExpandableInfo(title: String, body: String) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FocusSpacing.lg, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = FocusTheme.palette.accent,
            )
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = FocusTheme.palette.accent,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(if (expanded) 90f else 0f),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun SettingsStatusRow(
    label: String,
    active: Boolean,
    onInfoClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val strings = FocusTheme.strings
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = FocusSpacing.lg, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = FocusTheme.palette.textPrimary,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (onInfoClick != null) {
                SettingInfoIconButton(
                    onClick = onInfoClick,
                    contentDescriptionText = String.format(strings.onboarding.aboutPermCdFmt, label),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        StatusPill(
            label = if (active) strings.common.active else strings.common.fix,
            tint = if (active) FocusTheme.palette.success else FocusTheme.palette.warning,
            background = if (active) FocusTheme.palette.successSoft else FocusTheme.palette.warningSoft,
            icon = if (active) AppIcons.Check else null,
        )
    }
}

@Composable
fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onInfoClick: (() -> Unit)? = null,
    onToggle: (Boolean) -> Unit,
) {
    val strings = FocusTheme.strings
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onToggle(!checked) }
            .padding(horizontal = FocusSpacing.lg, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) FocusTheme.palette.textPrimary else FocusTheme.palette.textSecondary,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (!enabled) {
                Spacer(Modifier.width(5.dp))
                Icon(
                    imageVector = AppIcons.Lock,
                    contentDescription = strings.common.locked,
                    tint = FocusTheme.palette.accent,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (onInfoClick != null) {
                SettingInfoIconButton(
                    onClick = onInfoClick,
                    contentDescriptionText = String.format(strings.onboarding.aboutPermCdFmt, label),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        FocusSwitch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onToggle,
        )
    }
}

@Composable
fun SettingsStepperRow(
    label: String,
    value: String,
    minusEnabled: Boolean = true,
    plusEnabled: Boolean = true,
    onInfoClick: (() -> Unit)? = null,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    val strings = FocusTheme.strings
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FocusSpacing.lg, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = FocusTheme.palette.textPrimary,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (onInfoClick != null) {
                SettingInfoIconButton(
                    onClick = onInfoClick,
                    contentDescriptionText = String.format(strings.onboarding.aboutPermCdFmt, label),
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepperChip(label = "-", enabled = minusEnabled, onClick = onMinus)
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = FocusTheme.palette.accent,
            )
            StepperChip(label = "+", enabled = plusEnabled, onClick = onPlus)
        }
    }
}

@Composable
private fun StepperChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(FocusRadius.sm))
            .background(FocusTheme.palette.surfaceElevated)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = FocusTheme.palette.textPrimary,
        )
    }
}

@Composable
fun RestoreBackupDialog(
    input: String,
    onInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = FocusTheme.strings
    val st = strings.settings
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(
                text = st.restoreBackupTitle,
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
        },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text(st.pasteJsonLabel) },
                maxLines = 8,
                shape = RoundedCornerShape(FocusRadius.md),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FocusTheme.palette.accent,
                    unfocusedBorderColor = FocusTheme.palette.surfaceStroke,
                    focusedLabelColor = FocusTheme.palette.accent,
                    unfocusedLabelColor = FocusTheme.palette.textMuted,
                    focusedTextColor = FocusTheme.palette.textPrimary,
                    unfocusedTextColor = FocusTheme.palette.textPrimary,
                    cursorColor = FocusTheme.palette.accent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(enabled = input.trim().startsWith("{"), onClick = onConfirm) {
                Text(
                    text = st.restoreAction,
                    color = if (input.trim().startsWith("{")) FocusTheme.palette.accent else FocusTheme.palette.textMuted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.common.cancel, color = FocusTheme.palette.textSecondary)
            }
        },
    )
}

@Composable
fun OemGuidanceDialog(
    guidance: OemGuidance,
    onOpenBattery: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val st = FocusTheme.strings.settings
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(
                text = guidance.title,
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                guidance.steps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenBattery) {
                Text(st.batteryAction, color = FocusTheme.palette.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenAppInfo) {
                Text(st.appInfoAction, color = FocusTheme.palette.textSecondary)
            }
        },
    )
}

@Composable
fun DeleteDataConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = FocusTheme.strings
    val st = strings.settings
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(
                text = st.deleteAllTitle,
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
        },
        text = {
            Text(
                text = st.deleteAllBody,
                style = MaterialTheme.typography.bodyMedium,
                color = FocusTheme.palette.textSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(strings.common.delete, color = FocusTheme.palette.danger)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.common.cancel, color = FocusTheme.palette.textSecondary)
            }
        },
    )
}
