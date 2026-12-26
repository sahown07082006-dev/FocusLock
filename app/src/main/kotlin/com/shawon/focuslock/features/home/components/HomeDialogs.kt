package com.shawon.focuslock.features.home.components

import android.os.Build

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.time.TimeUtils


@Composable
fun CustomDurationDialog(
    input: String,
    onInputChange: (String) -> Unit,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = FocusTheme.strings
    val h = strings.home
    val c = strings.common
    val parsed = input.toIntOrNull()
    val valid = parsed != null && parsed in 1..4320
    val multiDayPresets = listOf(180, 720, 1440, 2880, 4320)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(
                text = h.customDurationTitle,
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        if (it.length <= 4) onInputChange(it.filter { ch -> ch.isDigit() })
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(FocusRadius.md),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(h.minutesRangeLabel) },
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
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    multiDayPresets.forEach { preset ->
                        val selected = parsed == preset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(FocusRadius.sm))
                                .background(
                                    if (selected) FocusTheme.palette.accentSoft
                                    else FocusTheme.palette.surfaceElevated,
                                )
                                .clickable { onInputChange(preset.toString()) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = TimeUtils.formatDurationMinutes(preset, strings.time),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) FocusTheme.palette.accent else FocusTheme.palette.textPrimary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { parsed?.let(onConfirm) }) {
                Text(
                    text = c.set,
                    color = if (valid) FocusTheme.palette.accent else FocusTheme.palette.textMuted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(c.cancel, color = FocusTheme.palette.textSecondary)
            }
        },
    )
}

@Composable
fun LongSessionConfirmDialog(
    selectedMinutes: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = FocusTheme.strings
    val h = strings.home
    val c = strings.common
    val endWall = System.currentTimeMillis() + selectedMinutes * 60_000L
    val endLabel = TimeUtils.formatDateWithAsciiDigits(endWall, "EEE, MMM d • h:mm a", strings.isBangla)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(
                text = h.startLongSessionTitle,
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
        },
        text = {
            Text(
                text = "${TimeUtils.formatDurationMinutes(selectedMinutes, strings.time)} • ${h.endsPrefix} $endLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = FocusTheme.palette.textSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(c.start, color = FocusTheme.palette.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(c.cancel, color = FocusTheme.palette.textSecondary)
            }
        },
    )
}

@Composable
fun ProtectionDisabledWarningDialog(
    onEnableProtection: () -> Unit,
    onStartTimerOnly: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
    val h = strings.home
    val c = strings.common
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(
                text = h.protectionOffTitle,
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = h.protectionOffBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Text(
                        text = if (isBn) {
                            "Android 13+ সাইডলোড: আগে Accessibility একবার চালুর চেষ্টা করুন, তারপর App Info > ⋮ > Allow restricted settings অন করুন।"
                        } else {
                            "Android 13+ sideload tip: tap the Accessibility toggle once first, then open App Info > ⋮ > Allow restricted settings."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = FocusTheme.palette.warning,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onEnableProtection) {
                Text(c.enable, color = FocusTheme.palette.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onStartTimerOnly) {
                Text(
                    text = h.timerOnly,
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.textMuted,
                )
            }
        },
    )
}

@Composable
fun EmptyBlocklistWarningDialog(
    onChooseApps: () -> Unit,
    onStartAnyway: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = FocusTheme.strings.isBangla
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(
                text = if (isBn) "কোনো ব্লক অ্যাপ নেই" else "No apps blocked",
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
        },
        text = {
            Text(
                text = if (isBn) {
                    "আপনি Blocklist মোডে আছেন, কিন্তু কোনো অ্যাপ বাছাই করেননি—তাই এই সেশনে কোনো অ্যাপই ব্লক হবে না।"
                } else {
                    "You're in Blocklist mode with 0 apps selected, so nothing will be blocked during this session."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = FocusTheme.palette.textSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onChooseApps) {
                Text(
                    text = if (isBn) "অ্যাপ বাছাই করুন" else "Choose apps",
                    color = FocusTheme.palette.accent,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onStartAnyway) {
                Text(
                    text = if (isBn) "তবুও শুরু করুন" else "Start anyway",
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.textMuted,
                )
            }
        },
    )
}
