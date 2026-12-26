package com.shawon.focuslock.features.routines

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusListRow
import com.shawon.focuslock.core.designsystem.FocusSegmentedControl
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.FocusTopBar
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.AutoStartTourEffect
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.SettingInfoIconButton
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.Routine
import com.shawon.focuslock.scheduler.routines.RoutineOverlapWarning
import java.util.UUID

data class RoutineEditorDraft(
    val id: String = UUID.randomUUID().toString(),
    val isNew: Boolean = true,
    val name: String = "Morning Focus",
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val durationMinutes: Int = 45,
    val repeatDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val enabled: Boolean = true,
    val allowedPackages: Set<String> = emptySet(),
    val lastTriggeredDayKey: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val lockedUntilWallMs: Long? = null,
    val blockingMode: BlockingMode = BlockingMode.ALLOWLIST,
) {
    fun isLocked(nowWallMs: Long = System.currentTimeMillis()): Boolean =
        (lockedUntilWallMs ?: 0L) > nowWallMs

    fun toRoutine(): Routine = Routine(
        id = id,
        name = name.trim().ifBlank { "Focus Routine" },
        startHour = startHour.coerceIn(0, 23),
        startMinute = startMinute.coerceIn(0, 59),
        durationMinutes = durationMinutes.coerceIn(5, 720),
        repeatDays = repeatDays.ifEmpty { setOf(1, 2, 3, 4, 5) },
        enabled = if (isLocked()) true else enabled,
        allowedPackages = allowedPackages,
        lastTriggeredDayKey = lastTriggeredDayKey,
        createdAtMs = createdAtMs,
        lockedUntilWallMs = lockedUntilWallMs,
        blockingMode = blockingMode,
    )

    companion object {
        fun fromRoutine(routine: Routine) = RoutineEditorDraft(
            id = routine.id,
            isNew = false,
            name = routine.name,
            startHour = routine.startHour,
            startMinute = routine.startMinute,
            durationMinutes = routine.durationMinutes,
            repeatDays = routine.repeatDays,
            enabled = routine.enabled,
            allowedPackages = routine.allowedPackages,
            lastTriggeredDayKey = routine.lastTriggeredDayKey,
            createdAtMs = routine.createdAtMs,
            lockedUntilWallMs = routine.lockedUntilWallMs,
            blockingMode = routine.blockingMode,
        )
    }
}

@Composable
fun RoutineEditorScreen(
    draft: RoutineEditorDraft,
    overlaps: List<RoutineOverlapWarning>,
    onDraftChange: (RoutineEditorDraft) -> Unit,
    onPickAllowedApps: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    val tour = LocalTourController.current
    AutoStartTourEffect(TourId.ROUTINE_EDITOR)
    val strings = FocusTheme.strings
    val rt = strings.routines
    val c = strings.common
    val initialDraft = remember(draft.id) { draft }
    var showDiscardDialog by remember { mutableStateOf(false) }
    val hasUnsavedChanges = !draft.isLocked() && (
        draft.name != initialDraft.name ||
            draft.startHour != initialDraft.startHour ||
            draft.startMinute != initialDraft.startMinute ||
            draft.durationMinutes != initialDraft.durationMinutes ||
            draft.repeatDays != initialDraft.repeatDays ||
            draft.allowedPackages != initialDraft.allowedPackages ||
            draft.blockingMode != initialDraft.blockingMode
        )
    val handleBack = {
        if (hasUnsavedChanges) showDiscardDialog = true else onBack()
    }
    BackHandler(onBack = handleBack)
    val now = System.currentTimeMillis()
    val isLocked = !draft.isNew && draft.isLocked(now)
    val lockRemainingMs = ((draft.lockedUntilWallMs ?: 0L) - now).coerceAtLeast(0L)
    val nameValid = draft.name.trim().isNotEmpty()
    val canSave = nameValid && draft.repeatDays.isNotEmpty() && draft.durationMinutes in 5..720

    val context = LocalContext.current
    var pendingLockMinutes by remember { mutableStateOf<Int?>(null) }
    var showDurationDialog by remember { mutableStateOf(false) }
    var customDurationInput by remember { mutableStateOf(draft.durationMinutes.toString()) }
    val lockOptions = listOf(360, 1440, 4320, 10080, 21600)

    val endTotalMin = (draft.startHour * 60 + draft.startMinute + draft.durationMinutes) % 1440
    val scheduleSummary = "${TimeUtils.formatTimeOfDay(draft.startHour, draft.startMinute)} – ${TimeUtils.formatTimeOfDay(endTotalMin / 60, endTotalMin % 60)}"

    Scaffold(
        containerColor = FocusTheme.palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.background(FocusTheme.palette.background).statusBarsPadding()) {
                FocusTopBar(
                    title = when {
                        isLocked -> rt.lockedRoutineTitle
                        draft.isNew -> rt.newRoutineTitle
                        else -> rt.editRoutineTitle
                    },
                    onBack = handleBack,
                    trailing = {
                        HelpIconButton(
                            onClick = { tour?.openHelpMenu(TourId.ROUTINE_EDITOR) },
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    },
                )
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FocusTheme.palette.background)
                    .navigationBarsPadding()
                    .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
            ) {
                PrimaryActionButton(
                    text = if (isLocked) rt.saveLockExt else rt.saveRoutine,
                    icon = if (isLocked) AppIcons.Lock else AppIcons.Check,
                    enabled = canSave,
                    onClick = onSave,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
        ) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { if (!isLocked) onDraftChange(draft.copy(name = it.take(40))) },
                readOnly = isLocked,
                enabled = !isLocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .tourTarget(tour, "routine_name_field"),
                label = { Text(rt.routineNameLabel) },
                singleLine = true,
                isError = !nameValid,
                supportingText = if (!nameValid) {
                    { Text(rt.enterNameError, color = FocusTheme.palette.danger) }
                } else {
                    null
                },
                shape = RoundedCornerShape(FocusRadius.md),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FocusTheme.palette.accent,
                    unfocusedBorderColor = FocusTheme.palette.surfaceStroke,
                    focusedContainerColor = FocusTheme.palette.surface,
                    unfocusedContainerColor = FocusTheme.palette.surface,
                    disabledContainerColor = FocusTheme.palette.surface,
                    disabledBorderColor = FocusTheme.palette.surfaceStroke,
                    disabledTextColor = FocusTheme.palette.textSecondary,
                    disabledLabelColor = FocusTheme.palette.textMuted,
                    focusedLabelColor = FocusTheme.palette.accent,
                    unfocusedLabelColor = FocusTheme.palette.textMuted,
                    focusedTextColor = FocusTheme.palette.textPrimary,
                    unfocusedTextColor = FocusTheme.palette.textPrimary,
                    cursorColor = FocusTheme.palette.accent,
                ),
            )

            FocusCard(
                padding = 0.dp,
                modifier = Modifier
                    .alpha(if (isLocked) 0.65f else 1f)
                    .tourTarget(tour, "routine_schedule_card"),
            ) {
                Column(modifier = Modifier.padding(FocusSpacing.lg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = rt.startTime,
                            style = MaterialTheme.typography.labelMedium,
                            color = FocusTheme.palette.textMuted,
                        )
                        StatusPill(
                            label = scheduleSummary,
                            tint = FocusTheme.palette.accent,
                            background = FocusTheme.palette.accentSoft,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(FocusRadius.md))
                                .background(if (isLocked) FocusTheme.palette.surface else FocusTheme.palette.accentSoft.copy(alpha = 0.7f))
                                .clickable(enabled = !isLocked) {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            onDraftChange(draft.copy(startHour = hour, startMinute = minute))
                                        },
                                        draft.startHour,
                                        draft.startMinute,
                                        false,
                                    ).show()
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = TimeUtils.formatTimeOfDay(draft.startHour, draft.startMinute),
                                style = MaterialTheme.typography.titleLarge,
                                color = FocusTheme.palette.accent,
                            )
                            if (!isLocked) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = AppIcons.Edit,
                                    contentDescription = null,
                                    tint = FocusTheme.palette.accent,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        if (!isLocked) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TimeAdjustChip("-1h") {
                                    onDraftChange(draft.copy(startHour = (draft.startHour + 23) % 24))
                                }
                                TimeAdjustChip("+1h") {
                                    onDraftChange(draft.copy(startHour = (draft.startHour + 1) % 24))
                                }
                                TimeAdjustChip("+15m") {
                                    val total = (draft.startHour * 60 + draft.startMinute + 15) % 1440
                                    onDraftChange(draft.copy(startHour = total / 60, startMinute = total % 60))
                                }
                            }
                        }
                    }
                }

                FocusDivider(horizontalPadding = FocusSpacing.lg)

                Column(modifier = Modifier.padding(FocusSpacing.lg)) {
                    Text(
                        text = rt.duration,
                        style = MaterialTheme.typography.labelMedium,
                        color = FocusTheme.palette.textMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(FocusRadius.md))
                                .background(if (isLocked) FocusTheme.palette.surface else FocusTheme.palette.surfaceElevated)
                                .clickable(enabled = !isLocked) {
                                    customDurationInput = draft.durationMinutes.toString()
                                    showDurationDialog = true
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = TimeUtils.formatDurationMinutes(draft.durationMinutes, strings.time),
                                style = MaterialTheme.typography.titleLarge,
                                color = FocusTheme.palette.textPrimary,
                            )
                            if (!isLocked) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = AppIcons.Edit,
                                    contentDescription = null,
                                    tint = FocusTheme.palette.textSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        if (!isLocked) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TimeAdjustChip("-15m") {
                                    onDraftChange(draft.copy(durationMinutes = (draft.durationMinutes - 15).coerceAtLeast(5)))
                                }
                                TimeAdjustChip("+15m") {
                                    onDraftChange(draft.copy(durationMinutes = (draft.durationMinutes + 15).coerceAtMost(720)))
                                }
                                TimeAdjustChip("+1h") {
                                    onDraftChange(draft.copy(durationMinutes = (draft.durationMinutes + 60).coerceAtMost(720)))
                                }
                            }
                        }
                    }
                }

                FocusDivider(horizontalPadding = FocusSpacing.lg)

                Column(modifier = Modifier.padding(FocusSpacing.lg)) {
                    Text(
                        text = rt.repeat,
                        style = MaterialTheme.typography.labelMedium,
                        color = FocusTheme.palette.textMuted,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        for (isoDay in 1..7) {
                            val active = isoDay in draft.repeatDays
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) FocusTheme.palette.accent
                                        else FocusTheme.palette.surfaceElevated,
                                    )
                                    .clickable(enabled = !isLocked) {
                                        val next = if (active && draft.repeatDays.size > 1) {
                                            draft.repeatDays - isoDay
                                        } else {
                                            draft.repeatDays + isoDay
                                        }
                                        onDraftChange(draft.copy(repeatDays = next))
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = TimeUtils.dayShortLabel(isoDay, strings.time),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) FocusTheme.palette.onAccent else FocusTheme.palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            FocusCard(
                padding = 0.dp,
                modifier = Modifier
                    .alpha(if (isLocked) 0.65f else 1f)
                    .tourTarget(tour, "routine_apps_card"),
            ) {
                FocusSegmentedControl(
                    options = listOf(
                        if (strings.isBangla) "অনুমোদিত" else "Allowlist",
                        if (strings.isBangla) "ব্লক তালিকা" else "Blocklist",
                    ),
                    selectedIndex = if (draft.blockingMode == BlockingMode.BLOCKLIST) 1 else 0,
                    onSelected = { idx ->
                        if (!isLocked) {
                            val next = if (idx == 1) BlockingMode.BLOCKLIST else BlockingMode.ALLOWLIST
                            onDraftChange(draft.copy(blockingMode = next))
                        }
                    },
                    modifier = Modifier.padding(horizontal = FocusSpacing.lg, vertical = 12.dp),
                )
                FocusDivider(horizontalPadding = FocusSpacing.lg)
                FocusListRow(
                    title = if (draft.blockingMode == BlockingMode.BLOCKLIST) {
                        if (strings.isBangla) "ব্লক করা অ্যাপ" else "Blocked apps"
                    } else {
                        rt.essentialApps
                    },
                    icon = AppIcons.Grid,
                    onClick = if (isLocked) null else onPickAllowedApps,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingInfoIconButton(
                                onClick = { tour?.showExplanation("focus_essential_apps") },
                                contentDescriptionText = rt.aboutEssentialsCd,
                            )
                            Text(
                                text = if (draft.allowedPackages.isEmpty()) rt.defaultLabel else "${draft.allowedPackages.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = FocusTheme.palette.textSecondary,
                            )
                            if (!isLocked) {
                                Icon(
                                    imageVector = AppIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = FocusTheme.palette.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                )
            }

            FocusCard(
                padding = FocusSpacing.lg,
                strokeColor = if (draft.isLocked(now)) FocusTheme.palette.accent.copy(alpha = 0.45f) else FocusTheme.palette.surfaceStroke.copy(alpha = 0.75f),
                modifier = Modifier.tourTarget(tour, "routine_lock_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(FocusRadius.sm))
                                .background(FocusTheme.palette.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Lock,
                                contentDescription = null,
                                tint = FocusTheme.palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isLocked) rt.routineLocked else rt.lockRoutine,
                                style = MaterialTheme.typography.titleMedium,
                                color = FocusTheme.palette.textPrimary,
                            )
                            Text(
                                text = if (draft.isLocked(now)) {
                                    "${TimeUtils.formatDurationMillisShort(lockRemainingMs, strings.time)} ${c.remaining}"
                                } else {
                                    rt.lockDesc
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (draft.isLocked(now)) FocusTheme.palette.accent else FocusTheme.palette.textMuted,
                            )
                        }
                    }
                    if (!isLocked && draft.lockedUntilWallMs != null) {
                        TextButton(onClick = { onDraftChange(draft.copy(lockedUntilWallMs = null)) }) {
                            Text(rt.clear, color = FocusTheme.palette.textSecondary)
                        }
                    }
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
                                        text = if (isLocked) "+$label" else label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FocusTheme.palette.textPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (draft.blockingMode == BlockingMode.BLOCKLIST && draft.allowedPackages.isEmpty()) {
                FocusCard(
                    padding = 12.dp,
                    containerColor = FocusTheme.palette.warningSoft,
                    strokeColor = FocusTheme.palette.warning.copy(alpha = 0.4f),
                ) {
                    Text(
                        text = if (strings.isBangla) {
                            "এই রুটিনটি Blocklist মোডে আছে এবং আলাদা কোনো অ্যাপ বাছাই করা হয়নি—ডিফল্ট ব্লকলিস্ট খালি থাকলে কোনো অ্যাপ ব্লক হবে না।"
                        } else {
                            "This routine uses Blocklist with no custom apps selected — if your default Blocklist is empty, nothing will be blocked."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                }
            }

            if (overlaps.isNotEmpty()) {
                FocusCard(
                    padding = 14.dp,
                    containerColor = FocusTheme.palette.warningSoft,
                    strokeColor = FocusTheme.palette.warning.copy(alpha = 0.45f),
                ) {
                    Text(
                        text = rt.scheduleOverlap,
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.warning,
                    )
                    Spacer(Modifier.height(4.dp))
                    overlaps.take(3).forEach { w ->
                        Text(
                            text = String.format(rt.overlapFmt, w.secondRoutineName, w.dayLabel),
                            style = MaterialTheme.typography.bodyMedium,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(FocusSpacing.xs))
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Text(
                    text = if (strings.isBangla) "পরিবর্তন বাদ দেবেন?" else "Discard changes?",
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                Text(
                    text = if (strings.isBangla) "আপনার করা পরিবর্তনগুলো সেভ হয়নি।" else "Your edits to this routine have not been saved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onBack()
                }) {
                    Text(if (strings.isBangla) "বাদ দিন" else "Discard", color = FocusTheme.palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(c.cancel, color = FocusTheme.palette.textSecondary)
                }
            },
        )
    }

    if (showDurationDialog) {
        val parsed = customDurationInput.toIntOrNull()
        val valid = parsed != null && parsed in 5..720
        AlertDialog(
            onDismissRequest = { showDurationDialog = false },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Text(
                    text = rt.duration,
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                OutlinedTextField(
                    value = customDurationInput,
                    onValueChange = {
                        if (it.length <= 3) customDurationInput = it.filter { ch -> ch.isDigit() }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(FocusRadius.md),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = {
                        Text(if (strings.isBangla) "মিনিট (5–720)" else "Minutes (5–720)")
                    },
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
                TextButton(
                    enabled = valid,
                    onClick = {
                        parsed?.let { onDraftChange(draft.copy(durationMinutes = it)) }
                        showDurationDialog = false
                    },
                ) {
                    Text(c.set, color = if (valid) FocusTheme.palette.accent else FocusTheme.palette.textMuted)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDurationDialog = false }) {
                    Text(c.cancel, color = FocusTheme.palette.textSecondary)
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
                    text = if (isLocked) rt.extendLockTitle else rt.newLockTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                val hasBlocking = PermissionManager.isAccessibilityEnabledInSettings(context) ||
                    PermissionManager.isUsageAccessGranted(context)
                val exactOk = PermissionManager.isExactAlarmGranted(context)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isLocked) {
                            String.format(rt.extendLockBodyFmt, TimeUtils.formatDurationMinutes(confirmMinutes, strings.time))
                        } else {
                            String.format(rt.newLockBodyFmt, TimeUtils.formatDurationMinutes(confirmMinutes, strings.time))
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                    if (!hasBlocking || !exactOk) {
                        val note = buildList {
                            if (!hasBlocking) add(if (strings.isBangla) "অ্যাক্সেসিবিলিটি/ইউজেস অ্যাক্সেস বন্ধ" else "Blocking permission is OFF")
                            if (!exactOk) add(if (strings.isBangla) "নির্ভুল অ্যালার্ম বন্ধ (দেরিতে শুরু হতে পারে)" else "Exact alarms OFF (may start late)")
                        }.joinToString(" • ")
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.warning,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val base = maxOf(System.currentTimeMillis(), draft.lockedUntilWallMs ?: 0L)
                    val target = if (isLocked) {
                        base + confirmMinutes * 60_000L
                    } else {
                        System.currentTimeMillis() + confirmMinutes * 60_000L
                    }
                    onDraftChange(draft.copy(enabled = true, lockedUntilWallMs = target))
                    pendingLockMinutes = null
                }) {
                    Text(rt.lockAction, color = FocusTheme.palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLockMinutes = null }) {
                    Text(c.cancel, color = FocusTheme.palette.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun TimeAdjustChip(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(FocusRadius.sm)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(FocusTheme.palette.surfaceElevated)
            .border(BorderStroke(0.75.dp, FocusTheme.palette.surfaceStroke), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = FocusTheme.palette.textPrimary,
        )
    }
}
