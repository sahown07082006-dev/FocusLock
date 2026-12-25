package com.shawon.focuslock.features.routines

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.EmptyStateView
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusIconButton
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.focusEnter
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusSwitch
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.AutoStartTourEffect
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.SettingInfoIconButton
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.Routine
import kotlinx.coroutines.delay


@Composable
fun RoutinesScreen(
    routines: List<Routine>,
    exactAlarmGranted: Boolean,
    computeNextTriggerMillis: (Routine) -> Long?,
    onToggleRoutine: (String, Boolean) -> Unit,
    onCreateRoutine: () -> Unit,
    onEditRoutine: (Routine) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
) {
    val tour = LocalTourController.current
    AutoStartTourEffect(TourId.ROUTINES)
    val strings = FocusTheme.strings
    val rt = strings.routines
    val c = strings.common
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var nowWallMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasAnyLocked = routines.any { it.isLocked(nowWallMs) }

    LaunchedEffect(hasAnyLocked) {
        if (hasAnyLocked) {
            while (true) {
                delay(30_000L)
                nowWallMs = System.currentTimeMillis()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
        verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.Routine,
                    contentDescription = null,
                    tint = FocusTheme.palette.textPrimary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = rt.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = FocusTheme.palette.textPrimary,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HelpIconButton(onClick = { tour?.openHelpMenu(TourId.ROUTINES) })
                FocusIconButton(
                    icon = AppIcons.Plus,
                    contentDescription = rt.newRoutineCd,
                    onClick = onCreateRoutine,
                    size = 38.dp,
                    iconSize = 18.dp,
                    tint = FocusTheme.palette.onAccent,
                    containerColor = FocusTheme.palette.accent,
                    strokeColor = null,
                    modifier = Modifier.tourTarget(tour, "routines_add_btn"),
                )
            }
        }

        if (!exactAlarmGranted) {
            FocusCard(
                padding = 12.dp,
                containerColor = FocusTheme.palette.warningSoft,
                strokeColor = FocusTheme.palette.warning.copy(alpha = 0.4f),
                onClick = onOpenExactAlarmSettings,
                modifier = Modifier.tourTarget(tour, "routines_exact_alarm_banner"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = AppIcons.Warning,
                        contentDescription = null,
                        tint = FocusTheme.palette.warning,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rt.exactAlarmsOff,
                            style = MaterialTheme.typography.titleMedium,
                            color = FocusTheme.palette.textPrimary,
                        )
                        Text(
                            text = rt.exactAlarmsSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                    SettingInfoIconButton(
                        onClick = { tour?.showExplanation("perm_exact_alarms") },
                        contentDescriptionText = rt.aboutExactAlarmsCd,
                    )
                    Text(
                        text = c.allow,
                        style = MaterialTheme.typography.labelLarge,
                        color = FocusTheme.palette.warning,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .tourTarget(tour, "routines_list"),
            verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
        ) {
            if (routines.isEmpty()) {
                EmptyStateView(
                    icon = AppIcons.Routine,
                    title = rt.emptyTitle,
                    subtitle = rt.emptySub,
                    actionText = rt.addRoutine,
                    onAction = onCreateRoutine,
                )
            } else {
                routines.forEachIndexed { idx, routine ->
                    val nextMs = remember(routine) { computeNextTriggerMillis(routine) }
                    RoutineCard(
                        routine = routine,
                        cardIndex = idx,
                        nowWallMs = nowWallMs,
                        nextTriggerMs = nextMs,
                        onToggle = { enabled ->
                            if (!(!enabled && routine.isLocked(nowWallMs))) {
                                onToggleRoutine(routine.id, enabled)
                            }
                        },
                        onEdit = { onEditRoutine(routine) },
                        onDelete = {
                            if (!routine.isLocked(nowWallMs)) {
                                pendingDeleteId = routine.id
                            }
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(FocusSpacing.sm))
    }

    val deleteTarget = pendingDeleteId
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Text(
                    text = rt.deleteTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                Text(
                    text = rt.deleteBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteRoutine(deleteTarget)
                    pendingDeleteId = null
                }) {
                    Text(c.delete, color = FocusTheme.palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(c.cancel, color = FocusTheme.palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun RoutineCard(
    routine: Routine,
    cardIndex: Int = 0,
    nowWallMs: Long,
    nextTriggerMs: Long?,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = FocusTheme.strings
    val rt = strings.routines
    val isLocked = routine.isLocked(nowWallMs)
    val lockRemainingMs = routine.lockRemainingMillis(nowWallMs)
    val isDaytime = routine.startHour in 5..17
    val iconTint = when {
        !routine.enabled -> FocusTheme.palette.textMuted
        isDaytime -> FocusTheme.palette.warning
        else -> FocusTheme.palette.accent
    }
    val iconBg = when {
        !routine.enabled -> FocusTheme.palette.surfaceElevated
        isDaytime -> FocusTheme.palette.warningSoft
        else -> FocusTheme.palette.accentSoft
    }
    val nextLabel = nextTriggerMs?.let {
        TimeUtils.formatDateWithAsciiDigits(it, "EEE, h:mm a", strings.isBangla)
    }

    val edgeColor = when {
        isLocked -> FocusTheme.palette.accent
        routine.enabled && routine.blockingMode == BlockingMode.BLOCKLIST -> FocusTheme.palette.warning
        routine.enabled -> FocusTheme.palette.success.copy(alpha = 0.8f)
        else -> null
    }
    FocusCard(
        padding = FocusSpacing.lg,
        hero = routine.enabled,
        accentEdgeColor = edgeColor,
        strokeColor = if (isLocked) FocusTheme.palette.accent.copy(alpha = 0.45f) else FocusTheme.palette.surfaceStroke.copy(alpha = 0.75f),
        onClick = onEdit,
        modifier = Modifier.focusEnter(cardIndex),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (routine.enabled) 1f else 0.72f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(FocusRadius.md))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isDaytime) AppIcons.Sun else AppIcons.Moon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = FocusTheme.palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${TimeUtils.formatTimeOfDay(routine.startHour, routine.startMinute)} • ${TimeUtils.formatDurationMinutes(routine.durationMinutes, strings.time)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            }
            Spacer(Modifier.width(8.dp))
            FocusSwitch(
                checked = routine.enabled,
                onCheckedChange = onToggle,
                enabled = !isLocked,
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (isoDay in 1..7) {
                val active = isoDay in routine.repeatDays
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(FocusRadius.pill))
                        .background(
                            when {
                                active && routine.enabled -> FocusTheme.palette.accentSoft
                                active -> FocusTheme.palette.surfaceElevated
                                else -> FocusTheme.palette.background.copy(alpha = 0.45f)
                            },
                        )
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = TimeUtils.dayFullShortLabel(isoDay, strings.time),
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            active && routine.enabled -> FocusTheme.palette.accent
                            active -> FocusTheme.palette.textSecondary
                            else -> FocusTheme.palette.textMuted.copy(alpha = 0.65f)
                        },
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        FocusDivider()
        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        label = if (routine.blockingMode == BlockingMode.BLOCKLIST) {
                            if (strings.isBangla) "ব্লকলিস্ট" else "Blocklist"
                        } else {
                            if (strings.isBangla) "অনুমোদিত" else "Allowlist"
                        },
                        tint = if (routine.blockingMode == BlockingMode.BLOCKLIST) FocusTheme.palette.danger else FocusTheme.palette.accent,
                        background = if (routine.blockingMode == BlockingMode.BLOCKLIST) FocusTheme.palette.dangerSoft else FocusTheme.palette.accentSoft,
                    )
                    if (!isLocked) {
                        Text(
                            text = if (routine.allowedPackages.isEmpty()) rt.defaultApps else "${routine.allowedPackages.size} ${rt.appsCountSuffix}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.textMuted,
                            maxLines = 1,
                        )
                    }
                }
                if (isLocked) {
                    StatusPill(
                        label = "${strings.common.locked} • ${TimeUtils.formatDurationMillisShort(lockRemainingMs, strings.time)}",
                        tint = FocusTheme.palette.accent,
                        background = FocusTheme.palette.accentSoft,
                        icon = AppIcons.Lock,
                    )
                } else if (routine.enabled && nextLabel != null) {
                    StatusPill(
                        label = nextLabel,
                        tint = FocusTheme.palette.textSecondary,
                        background = FocusTheme.palette.surfaceElevated,
                        icon = AppIcons.Clock,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (isLocked) AppIcons.Lock else AppIcons.Edit,
                        contentDescription = if (isLocked) rt.viewLockedCd else rt.editRoutineCd,
                        tint = if (isLocked) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
                if (!isLocked) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.Trash,
                            contentDescription = rt.deleteRoutineCd,
                            tint = FocusTheme.palette.danger,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}
