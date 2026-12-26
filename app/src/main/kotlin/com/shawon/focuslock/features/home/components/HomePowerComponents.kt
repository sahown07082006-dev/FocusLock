package com.shawon.focuslock.features.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.data.local.datastore.FocusTemplate
import com.shawon.focuslock.session.PomodoroState
import kotlinx.coroutines.delay

@Composable
fun PomodoroBreakCard(
    pomodoroState: PomodoroState,
    onStartNextNow: () -> Unit,
    onCancel: () -> Unit,
) {
    val isBn = FocusTheme.strings.isBangla
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val remaining = (pomodoroState.breakEndWallMs - nowMs).coerceAtLeast(0L)

    LaunchedEffect(pomodoroState.breakEndWallMs) {
        while (System.currentTimeMillis() < pomodoroState.breakEndWallMs) {
            delay(1_000L)
            nowMs = System.currentTimeMillis()
        }
        nowMs = System.currentTimeMillis()
        onStartNextNow()
    }

    FocusCard(
        padding = 14.dp,
        containerColor = FocusTheme.palette.successSoft,
        strokeColor = FocusTheme.palette.success.copy(alpha = 0.45f),
        accentEdgeColor = FocusTheme.palette.success,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "পোমোডোরো বিরতি (${pomodoroState.currentCycle}/${pomodoroState.totalCycles})" else "Pomodoro Break (${pomodoroState.currentCycle}/${pomodoroState.totalCycles})",
                    style = MaterialTheme.typography.titleMedium,
                    color = FocusTheme.palette.textPrimary,
                )
                Text(
                    text = if (isBn) "পরের ${pomodoroState.focusMinutes}মি ফোকাস শুরু হবে ${TimeUtils.formatCountdown(remaining)} পর" else "Next ${pomodoroState.focusMinutes}m focus starts in ${TimeUtils.formatCountdown(remaining)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            }
            StatusPill(
                label = TimeUtils.formatCountdown(remaining),
                tint = FocusTheme.palette.success,
                background = FocusTheme.palette.surface,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryActionButton(
                text = if (isBn) "এখনই শুরু" else "Start next",
                onClick = onStartNextNow,
                modifier = Modifier.weight(1f),
            )
            SecondaryActionButton(
                text = if (isBn) "বাতিল" else "End",
                onClick = onCancel,
                modifier = Modifier.weight(0.8f),
            )
        }
    }
}

@Composable
fun HomeTemplatesRow(
    templates: List<FocusTemplate>,
    selectedMinutes: Int,
    pendingStrict: Boolean,
    onApplyTemplate: (FocusTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onOpenSaveTemplate: () -> Unit,
    onOpenPomodoro: () -> Unit,
) {
    val isBn = FocusTheme.strings.isBangla
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "pomodoro") {
            TemplatePillChip(
                label = if (isBn) "পোমোডোরো" else "Pomodoro",
                icon = AppIcons.Timer,
                highlighted = false,
                onClick = onOpenPomodoro,
            )
        }
        items(templates, key = { it.id }) { tpl ->
            val matches = tpl.durationMinutes == selectedMinutes && tpl.strictLocked == pendingStrict
            TemplatePillChip(
                label = "${tpl.name} ${TimeUtils.formatDurationMinutes(tpl.durationMinutes, FocusTheme.strings.time)}",
                icon = if (tpl.strictLocked) AppIcons.Lock else AppIcons.Leaf,
                highlighted = matches,
                onClick = { onApplyTemplate(tpl) },
                onDelete = if (!tpl.isBuiltIn) ({ onDeleteTemplate(tpl.id) }) else null,
            )
        }
        item(key = "save_tpl") {
            TemplatePillChip(
                label = if (isBn) "সেভ" else "Save",
                icon = AppIcons.Plus,
                highlighted = false,
                onClick = onOpenSaveTemplate,
            )
        }
    }
}

@Composable
private fun TemplatePillChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(FocusRadius.pill)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(if (highlighted) FocusTheme.palette.accentSoft else FocusTheme.palette.surface)
            .border(
                BorderStroke(
                    0.8.dp,
                    if (highlighted) FocusTheme.palette.accent else FocusTheme.palette.surfaceStroke.copy(alpha = 0.8f),
                ),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (highlighted) FocusTheme.palette.accent else FocusTheme.palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onDelete != null) {
            Spacer(Modifier.width(2.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(FocusRadius.pill))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.Close,
                    contentDescription = "Delete",
                    tint = FocusTheme.palette.textMuted,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
fun IntentionAndStrictRow(
    intention: String,
    strictForSession: Boolean,
    onClickIntention: () -> Unit,
    onToggleStrict: () -> Unit,
) {
    val isBn = FocusTheme.strings.isBangla
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(FocusRadius.md))
                .background(FocusTheme.palette.surface)
                .border(BorderStroke(0.75.dp, FocusTheme.palette.surfaceStroke.copy(alpha = 0.8f)), RoundedCornerShape(FocusRadius.md))
                .clickable(onClick = onClickIntention)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.Edit,
                contentDescription = null,
                tint = FocusTheme.palette.textMuted,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = intention.ifBlank { if (isBn) "লক্ষ্য নোট যোগ করুন (ঐচ্ছিক)" else "Add session goal (optional)" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (intention.isBlank()) FocusTheme.palette.textMuted else FocusTheme.palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(FocusRadius.md))
                .background(if (strictForSession) FocusTheme.palette.accentSoft else FocusTheme.palette.surface)
                .border(
                    BorderStroke(
                        0.85.dp,
                        if (strictForSession) FocusTheme.palette.accent else FocusTheme.palette.surfaceStroke.copy(alpha = 0.8f),
                    ),
                    RoundedCornerShape(FocusRadius.md),
                )
                .clickable(onClick = onToggleStrict)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.Lock,
                contentDescription = null,
                tint = if (strictForSession) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (isBn) "কঠোর" else "Strict",
                style = MaterialTheme.typography.labelLarge,
                color = if (strictForSession) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
            )
        }
    }
}

@Composable
fun IntentionInputDialog(
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
    var text by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(if (isBn) "সেশনের লক্ষ্য" else "Session goal", style = MaterialTheme.typography.titleLarge, color = FocusTheme.palette.textPrimary)
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 60) text = it },
                singleLine = true,
                shape = RoundedCornerShape(FocusRadius.md),
                placeholder = { Text(if (isBn) "যেমন: Physics Ch. 4 শেষ করা" else "e.g., Finish Physics Ch. 4") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FocusTheme.palette.accent,
                    unfocusedBorderColor = FocusTheme.palette.surfaceStroke,
                    focusedTextColor = FocusTheme.palette.textPrimary,
                    unfocusedTextColor = FocusTheme.palette.textPrimary,
                    cursorColor = FocusTheme.palette.accent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }) {
                Text(strings.common.save, color = FocusTheme.palette.accent)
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
fun SaveTemplateDialog(
    durationMinutes: Int,
    strictLocked: Boolean,
    intention: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
    var name by remember { mutableStateOf(intention.take(20)) }
    val valid = name.trim().isNotEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(if (isBn) "টেমপ্লেট সেভ করুন" else "Save template", style = MaterialTheme.typography.titleLarge, color = FocusTheme.palette.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${TimeUtils.formatDurationMinutes(durationMinutes, strings.time)}" + if (strictLocked) (if (isBn) " • কঠোর মোড" else " • Strict") else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.accent,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    singleLine = true,
                    shape = RoundedCornerShape(FocusRadius.md),
                    label = { Text(if (isBn) "টেমপ্লেটের নাম" else "Template name") },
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
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onConfirm(name.trim()) }) {
                Text(strings.common.save, color = if (valid) FocusTheme.palette.accent else FocusTheme.palette.textMuted)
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
fun PomodoroSetupDialog(
    onStart: (focusMin: Int, breakMin: Int, cycles: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
    var focusMin by remember { mutableIntStateOf(25) }
    var breakMin by remember { mutableIntStateOf(5) }
    var cycles by remember { mutableIntStateOf(4) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(if (isBn) "পোমোডোরো সাইকেল" else "Pomodoro cycle", style = MaterialTheme.typography.titleLarge, color = FocusTheme.palette.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Triple(25, 5, 4), Triple(50, 10, 2), Triple(45, 10, 3)).forEach { (f, b, c) ->
                        val active = focusMin == f && breakMin == b && cycles == c
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(FocusRadius.sm))
                                .background(if (active) FocusTheme.palette.accentSoft else FocusTheme.palette.surfaceElevated)
                                .clickable {
                                    focusMin = f; breakMin = b; cycles = c
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$f/$b ×$c",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) FocusTheme.palette.accent else FocusTheme.palette.textPrimary,
                            )
                        }
                    }
                }
                PomoStepperRow(if (isBn) "ফোকাস" else "Focus", "$focusMin${strings.time.unitMin}",
                    onMinus = { focusMin = (focusMin - 5).coerceAtLeast(5) },
                    onPlus = { focusMin = (focusMin + 5).coerceAtMost(180) },
                )
                PomoStepperRow(if (isBn) "বিরতি" else "Break", "$breakMin${strings.time.unitMin}",
                    onMinus = { breakMin = (breakMin - 1).coerceAtLeast(1) },
                    onPlus = { breakMin = (breakMin + 1).coerceAtMost(60) },
                )
                PomoStepperRow(if (isBn) "সাইকেল" else "Cycles", "$cycles",
                    onMinus = { cycles = (cycles - 1).coerceAtLeast(2) },
                    onPlus = { cycles = (cycles + 1).coerceAtMost(12) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onStart(focusMin, breakMin, cycles) }) {
                Text(strings.common.start, color = FocusTheme.palette.accent)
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
private fun PomoStepperRow(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = FocusTheme.palette.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(FocusRadius.sm)).background(FocusTheme.palette.surfaceElevated).clickable(onClick = onMinus),
                contentAlignment = Alignment.Center,
            ) { Text("-", color = FocusTheme.palette.textPrimary) }
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = FocusTheme.palette.accent)
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(FocusRadius.sm)).background(FocusTheme.palette.surfaceElevated).clickable(onClick = onPlus),
                contentAlignment = Alignment.Center,
            ) { Text("+", color = FocusTheme.palette.textPrimary) }
        }
    }
}
