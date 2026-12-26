package com.shawon.focuslock.features.home

import android.os.Build

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusLockBrandMark
import com.shawon.focuslock.core.designsystem.FocusAmbientHalo
import com.shawon.focuslock.core.designsystem.FocusMotion
import com.shawon.focuslock.core.designsystem.focusEnter
import com.shawon.focuslock.core.designsystem.FocusProgressRing
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.AutoStartTourEffect
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.permissions.RestrictedGuideTarget
import com.shawon.focuslock.core.permissions.RestrictedPermissionGuideSheet
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.core.update.ReleaseUpdateInfo
import com.shawon.focuslock.data.cache.InstalledAppsRepository
import com.shawon.focuslock.data.local.datastore.FocusTemplate
import com.shawon.focuslock.domain.model.ActiveSessionSnapshot
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.ProtectionHealth
import com.shawon.focuslock.domain.model.ProtectionStatus
import com.shawon.focuslock.features.home.components.AnalogTickRuler
import com.shawon.focuslock.features.home.components.CustomDurationDialog
import com.shawon.focuslock.features.home.components.EmptyBlocklistWarningDialog
import com.shawon.focuslock.features.home.components.LongSessionConfirmDialog
import com.shawon.focuslock.features.home.components.HomeTemplatesRow
import com.shawon.focuslock.features.home.components.IntentionAndStrictRow
import com.shawon.focuslock.features.home.components.IntentionInputDialog
import com.shawon.focuslock.features.home.components.PomodoroBreakCard
import com.shawon.focuslock.features.home.components.PomodoroSetupDialog
import com.shawon.focuslock.features.home.components.ProtectionDisabledWarningDialog
import com.shawon.focuslock.features.home.components.SaveTemplateDialog
import com.shawon.focuslock.session.PomodoroPhase
import com.shawon.focuslock.session.PomodoroState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    defaultDurationMinutes: Int,
    initialSelectedMinutes: Int = defaultDurationMinutes,
    onSelectedMinutesChange: (Int) -> Unit = {},
    allowedCount: Int,
    hapticsEnabled: Boolean,
    protectionHealth: ProtectionHealth,
    sessionSnapshot: ActiveSessionSnapshot,
    todayMinutes: Int = 0,
    dailyGoalMinutes: Int = 60,
    currentStreakDays: Int = 0,
    allowedPackages: Set<String> = emptySet(),
    blockingMode: BlockingMode = BlockingMode.ALLOWLIST,
    installedAppsRepository: InstalledAppsRepository? = null,
    onStartSession: (Int) -> Unit,
    onResumeRecovered: () -> Unit,
    onDismissRecovered: () -> Unit,
    onEditEssentials: () -> Unit,
    onOpenSettings: () -> Unit,
    availableUpdate: ReleaseUpdateInfo? = null,
    onOpenUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    intention: String = "",
    onIntentionChange: (String) -> Unit = {},
    pendingStrictLock: Boolean = false,
    onPendingStrictLockChange: (Boolean) -> Unit = {},
    templates: List<FocusTemplate> = emptyList(),
    onSaveTemplate: (name: String, durationMin: Int, strict: Boolean, intention: String) -> Unit = { _, _, _, _ -> },
    onDeleteTemplate: (id: String) -> Unit = {},
    pomodoroState: PomodoroState = PomodoroState(),
    onStartPomodoro: (focusMin: Int, breakMin: Int, cycles: Int) -> Unit = { _, _, _ -> },
    onSkipPomodoroBreak: () -> Unit = {},
    onCancelPomodoro: () -> Unit = {},
    onOpenProtectionHealth: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val animationsEnabled = FocusTheme.animationsEnabled
    val tour = LocalTourController.current
    AutoStartTourEffect(TourId.HOME)
    val strings = FocusTheme.strings
    val h = strings.home
    val c = strings.common

    var selectedMinutes by remember {
        mutableIntStateOf(initialSelectedMinutes.coerceIn(1, 4320))
    }
    LaunchedEffect(initialSelectedMinutes) {
        if (initialSelectedMinutes in 1..4320 && initialSelectedMinutes != selectedMinutes) {
            selectedMinutes = initialSelectedMinutes
        }
    }
    LaunchedEffect(selectedMinutes) {
        onSelectedMinutesChange(selectedMinutes)
    }
    var isProgrammaticScroll by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showLongSessionConfirm by remember { mutableStateOf(false) }
    var showProtectionWarning by remember { mutableStateOf(false) }
    var showEmptyBlocklistWarning by remember { mutableStateOf(false) }
    var showAccGuideSheet by remember { mutableStateOf(false) }
    var pendingPomodoro by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var customInput by remember { mutableStateOf(selectedMinutes.toString()) }
    var showIntentionDialog by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showPomodoroDialog by remember { mutableStateOf(false) }

    val latestMinutes by rememberUpdatedState(selectedMinutes)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val dialScale = remember { Animatable(1f) }

    val dateLabel = remember(strings.isBangla) {
        TimeUtils.formatDateWithAsciiDigits(System.currentTimeMillis(), "EEE, MMM d", strings.isBangla)
    }

    val presets = listOf(15, 30, 45, 60)
    val initialTickIdx = ((initialSelectedMinutes.coerceIn(5, 120) - 5) / 5).coerceIn(0, 23)
    val rulerState = rememberLazyListState(initialFirstVisibleItemIndex = initialTickIdx)

    val snappedTickMinutes by remember {
        derivedStateOf {
            val info = rulerState.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            val closest = info.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - center)
            }
            closest?.let { ((it.index + 1) * 5).coerceIn(5, 120) }
        }
    }

    LaunchedEffect(snappedTickMinutes, rulerState.isScrollInProgress) {
        val snapped = snappedTickMinutes
        if (!isProgrammaticScroll && rulerState.isScrollInProgress && snapped != null && snapped != selectedMinutes) {
            selectedMinutes = snapped
            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun scrollRulerTo(minutes: Int) {
        val idx = ((minutes.coerceIn(5, 120) - 5) / 5).coerceIn(0, 23)
        scope.launch {
            isProgrammaticScroll = true
            try {
                rulerState.animateScrollToItem(idx)
            } finally {
                isProgrammaticScroll = false
            }
        }
    }

    fun launchWithPulse(minutes: Int) {
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!animationsEnabled) {
            onStartSession(minutes)
            return
        }
        scope.launch {
            dialScale.animateTo(0.95f, tween(90, easing = FocusMotion.Easing))
            dialScale.animateTo(1f, tween(90, easing = FocusMotion.Easing))
            onStartSession(minutes)
        }
    }

    fun proceedStartOrPomodoro(skipBlocklistCheck: Boolean = false) {
        if (!skipBlocklistCheck && blockingMode == BlockingMode.BLOCKLIST && allowedCount == 0) {
            showEmptyBlocklistWarning = true
            return
        }
        if (protectionHealth.status == ProtectionStatus.ACCESSIBILITY_DISABLED) {
            showProtectionWarning = true
            return
        }
        val pomo = pendingPomodoro
        if (pomo != null) {
            pendingPomodoro = null
            onStartPomodoro(pomo.first, pomo.second, pomo.third)
        } else {
            launchWithPulse(selectedMinutes)
        }
    }

    fun triggerStart() {
        pendingPomodoro = null
        when {
            selectedMinutes > 120 -> showLongSessionConfirm = true
            else -> proceedStartOrPomodoro()
        }
    }

    val safeGoal = dailyGoalMinutes.coerceAtLeast(1)
    val goalProgress = (todayMinutes.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val goalPercent = (goalProgress * 100f).toInt().coerceIn(0, 100)
    val ringPreviewProgress = (selectedMinutes.coerceIn(1, 120) / 120f).coerceIn(0.04f, 1f)
    val timerPreviewText = if (selectedMinutes < 100) {
        String.format(Locale.US, "%02d:00", selectedMinutes)
    } else {
        TimeUtils.formatDurationMinutes(selectedMinutes, strings.time)
    }

    val pillTint = when {
        protectionHealth.status.isFullyProtected -> FocusTheme.palette.success
        protectionHealth.status == ProtectionStatus.ACCESSIBILITY_DISABLED -> FocusTheme.palette.danger
        else -> FocusTheme.palette.warning
    }
    val pillBg = when {
        protectionHealth.status.isFullyProtected -> FocusTheme.palette.successSoft
        protectionHealth.status == ProtectionStatus.ACCESSIBILITY_DISABLED -> FocusTheme.palette.dangerSoft
        else -> FocusTheme.palette.warningSoft
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FocusLockBrandMark(size = 28.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "FocusLock",
                        style = MaterialTheme.typography.titleLarge,
                        color = FocusTheme.palette.textPrimary,
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = FocusTheme.palette.textMuted,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    label = when {
                        protectionHealth.status.isFullyProtected -> h.protectedPill
                        protectionHealth.status == ProtectionStatus.ACCESSIBILITY_DISABLED -> c.off
                        else -> h.limitedPill
                    },
                    tint = pillTint,
                    background = pillBg,
                    icon = if (protectionHealth.status.isFullyProtected) AppIcons.ShieldCheck else AppIcons.Warning,
                    onClick = {
                        if (!protectionHealth.accessibilityEnabled && protectionHealth.accessibilityToggledInSettings) {
                            showAccGuideSheet = true
                        } else {
                            onOpenProtectionHealth()
                        }
                    },
                    modifier = Modifier.tourTarget(tour, "home_protection_pill"),
                )
                HelpIconButton(onClick = { tour?.openHelpMenu(TourId.HOME) })
            }
        }

        // Single highest-priority banner: Recovery > Pomodoro Break > Update Available
        when {
            sessionSnapshot.needsRecovery && sessionSnapshot.record != null -> {
                Spacer(Modifier.height(FocusSpacing.md))
                FocusCard(
                    padding = FocusSpacing.md,
                    containerColor = FocusTheme.palette.warningSoft,
                    strokeColor = FocusTheme.palette.warning.copy(alpha = 0.45f),
                    accentEdgeColor = FocusTheme.palette.warning,
                    modifier = Modifier.tourTarget(tour, "home_recovery_card").focusEnter(0),
                ) {
                    Text(
                        text = h.interruptedSession,
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = sessionSnapshot.interruptionNotice
                            ?: "${TimeUtils.formatCountdown(sessionSnapshot.remainingMillis)} ${c.remaining}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                    Spacer(Modifier.height(FocusSpacing.md))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryActionButton(
                            text = h.resume,
                            onClick = onResumeRecovered,
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryActionButton(
                            text = c.finish,
                            onClick = onDismissRecovered,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            pomodoroState.phase == PomodoroPhase.BREAK -> {
                Spacer(Modifier.height(FocusSpacing.md))
                PomodoroBreakCard(
                    pomodoroState = pomodoroState,
                    onStartNextNow = onSkipPomodoroBreak,
                    onCancel = onCancelPomodoro,
                )
            }
            availableUpdate != null -> {
                Spacer(Modifier.height(FocusSpacing.md))
                FocusCard(
                    padding = 12.dp,
                    containerColor = FocusTheme.palette.accentSoft,
                    strokeColor = FocusTheme.palette.accent.copy(alpha = 0.45f),
                    accentEdgeColor = FocusTheme.palette.accent,
                    onClick = onOpenUpdate,
                    modifier = Modifier.focusEnter(0),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppIcons.Refresh,
                            contentDescription = null,
                            tint = FocusTheme.palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isBangla) "নতুন আপডেট: v${availableUpdate.latestVersion}" else "Update available: v${availableUpdate.latestVersion}",
                                style = MaterialTheme.typography.titleMedium,
                                color = FocusTheme.palette.textPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = if (strings.isBangla) "নতুন কী আছে দেখতে ও আপডেট করতে ট্যাপ করুন" else "Tap to see what's new & update",
                                style = MaterialTheme.typography.labelSmall,
                                color = FocusTheme.palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismissUpdate),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = strings.common.close,
                                tint = FocusTheme.palette.textMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(FocusSpacing.md))

        // Hero watch dial
        Box(contentAlignment = Alignment.Center) {
            FocusAmbientHalo(active = true, color = FocusTheme.palette.accent, size = 260.dp)
            FocusProgressRing(
                progress = ringPreviewProgress,
                size = 232.dp,
                strokeWidth = 9.5.dp,
                indicatorColor = FocusTheme.palette.accent,
                showThumb = selectedMinutes <= 120,
                modifier = Modifier
                    .tourTarget(tour, "home_dial")
                    .graphicsLayer {
                        scaleX = dialScale.value
                        scaleY = dialScale.value
                    }
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { scrollRulerTo(latestMinutes) },
                        ) { change, _ ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            if (dx * dx + dy * dy < 900f) return@detectDragGestures
                            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
                            if (deg < 0.0) deg += 360.0
                            val raw = ((deg / 360.0) * 120.0).roundToInt().coerceIn(5, 120)
                            val snapped = (((raw + 2) / 5) * 5).coerceIn(5, 120)
                            if (snapped != latestMinutes) {
                                selectedMinutes = snapped
                                if (latestHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                    .clickable {
                        customInput = selectedMinutes.toString()
                        showCustomDialog = true
                    },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = AppIcons.Leaf,
                        contentDescription = null,
                        tint = FocusTheme.palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    AnimatedContent(
                        targetState = timerPreviewText,
                        transitionSpec = {
                            val ms = FocusMotion.duration(90, animationsEnabled)
                            fadeIn(tween(ms)) togetherWith fadeOut(tween(ms))
                        },
                        label = "dialDigitMorph",
                    ) { readout ->
                        Text(
                            text = readout,
                            style = if (readout.length > 5) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge,
                            color = FocusTheme.palette.textPrimary,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    var minuteBucket by remember { mutableLongStateOf(System.currentTimeMillis() / 60_000L) }
                    LaunchedEffect(Unit) {
                        while (true) {
                            delay(30_000L)
                            minuteBucket = System.currentTimeMillis() / 60_000L
                        }
                    }
                    val previewEndText = remember(selectedMinutes, strings.isBangla, minuteBucket) {
                        val endWall = System.currentTimeMillis() + selectedMinutes * 60_000L
                        val pat = if (selectedMinutes > 720) "EEE, h:mm a" else "h:mm a"
                        "${h.endsPrefix} ${TimeUtils.formatDateWithAsciiDigits(endWall, pat, strings.isBangla)}"
                    }
                    Text(
                        text = previewEndText,
                        style = MaterialTheme.typography.labelMedium,
                        color = FocusTheme.palette.textMuted,
                        maxLines = 1,
                    )
                    if (selectedMinutes > 120) {
                        Spacer(Modifier.height(4.dp))
                        StatusPill(
                            label = if (strings.isBangla) "দীর্ঘ সময়" else "Extended",
                            tint = FocusTheme.palette.accent,
                            background = FocusTheme.palette.accentSoft,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(FocusSpacing.md))

        // Time controls grouped directly beneath dial
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .tourTarget(tour, "home_presets"),
            verticalArrangement = Arrangement.spacedBy(FocusSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    DurationPresetChip(
                        value = "$preset${strings.time.unitMin}",
                        selected = selectedMinutes == preset,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedMinutes = preset
                            scrollRulerTo(preset)
                        },
                    )
                }
                DurationPresetChip(
                    value = h.custom,
                    selected = selectedMinutes !in presets,
                    modifier = Modifier.weight(1.28f),
                    onClick = {
                        customInput = selectedMinutes.toString()
                        showCustomDialog = true
                    },
                )
            }

            Box(modifier = Modifier.fillMaxWidth().alpha(if (selectedMinutes > 120) 0.45f else 1f)) {
                AnalogTickRuler(
                    rulerState = rulerState,
                    selectedMinutes = selectedMinutes.coerceAtMost(120),
                    onTickTap = { minutes ->
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedMinutes = minutes
                        scrollRulerTo(minutes)
                    },
                )
            }
        }

        Spacer(Modifier.height(FocusSpacing.md))

        // Intention + per-session Strict + Start CTA
        IntentionAndStrictRow(
            intention = intention,
            strictForSession = pendingStrictLock,
            onClickIntention = { showIntentionDialog = true },
            onToggleStrict = { onPendingStrictLockChange(!pendingStrictLock) },
        )

        Spacer(Modifier.height(FocusSpacing.sm))

        PrimaryActionButton(
            text = h.startFocus,
            icon = AppIcons.Play,
            onClick = { triggerStart() },
            enabled = !sessionSnapshot.needsRecovery,
            modifier = Modifier.tourTarget(tour, "home_start"),
        )

        Spacer(Modifier.height(FocusSpacing.lg))

        // Quick modes & templates tucked cleanly below primary CTA
        HomeTemplatesRow(
            templates = templates,
            selectedMinutes = selectedMinutes,
            pendingStrict = pendingStrictLock,
            onApplyTemplate = { tpl ->
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedMinutes = tpl.durationMinutes
                onIntentionChange(tpl.intention)
                onPendingStrictLockChange(tpl.strictLocked)
                if (tpl.durationMinutes <= 120) scrollRulerTo(tpl.durationMinutes)
            },
            onDeleteTemplate = onDeleteTemplate,
            onOpenSaveTemplate = { showSaveTemplateDialog = true },
            onOpenPomodoro = { showPomodoroDialog = true },
        )

        Spacer(Modifier.height(FocusSpacing.md))

        // 2-column Bento row: Today's progress + Essential/Blocked apps
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FocusCard(
                padding = 13.dp,
                hero = true,
                modifier = Modifier
                    .weight(1f)
                    .tourTarget(tour, "home_today_progress")
                    .focusEnter(1),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FocusProgressRing(
                        progress = goalProgress,
                        size = 40.dp,
                        strokeWidth = 4.dp,
                        ambientGlow = false,
                    ) {
                        Text(
                            text = "$goalPercent%",
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.textPrimary,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(FocusRadius.pill))
                            .background(FocusTheme.palette.accentSoft)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.Flame,
                            contentDescription = null,
                            tint = FocusTheme.palette.accent,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "$currentStreakDays${strings.time.unitDay}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.accent,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = h.todaysProgress,
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${TimeUtils.formatDurationMinutes(todayMinutes, strings.time)} / ${TimeUtils.formatDurationMinutes(safeGoal, strings.time)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = FocusTheme.palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FocusCard(
                padding = 13.dp,
                onClick = onEditEssentials,
                modifier = Modifier
                    .weight(1f)
                    .tourTarget(tour, "home_essentials")
                    .focusEnter(2),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        label = if (blockingMode == BlockingMode.BLOCKLIST) {
                            if (strings.isBangla) "ব্লকলিস্ট" else "Blocklist"
                        } else {
                            if (strings.isBangla) "অনুমোদিত" else "Allowlist"
                        },
                        tint = if (blockingMode == BlockingMode.BLOCKLIST) FocusTheme.palette.danger else FocusTheme.palette.accent,
                        background = if (blockingMode == BlockingMode.BLOCKLIST) FocusTheme.palette.dangerSoft else FocusTheme.palette.accentSoft,
                    )
                    Icon(
                        imageVector = AppIcons.ChevronRight,
                        contentDescription = h.editEssentialsCd,
                        tint = FocusTheme.palette.textMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (allowedPackages.isNotEmpty() && installedAppsRepository != null) {
                    EssentialAppIconsRow(
                        packages = allowedPackages,
                        installedAppsRepository = installedAppsRepository,
                    )
                } else {
                    Text(
                        text = if (blockingMode == BlockingMode.BLOCKLIST) {
                            if (allowedCount == 0) (if (strings.isBangla) "কোনো অ্যাপ ব্লক নেই" else "No apps blocked")
                            else if (strings.isBangla) "$allowedCount টি ব্লক" else "$allowedCount blocked"
                        } else {
                            if (allowedCount == 0) h.callsSystemOnly else "$allowedCount ${h.allowedSuffix}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (blockingMode == BlockingMode.BLOCKLIST) {
                        if (strings.isBangla) "ব্লক করা অ্যাপ" else "Blocked apps"
                    } else {
                        h.essentialApps
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(FocusSpacing.lg))
    }

    if (showCustomDialog) {
        CustomDurationDialog(
            input = customInput,
            onInputChange = { customInput = it },
            onConfirm = { value ->
                selectedMinutes = value
                showCustomDialog = false
                if (value <= 120) scrollRulerTo(value)
            },
            onDismiss = { showCustomDialog = false },
        )
    }

    if (showLongSessionConfirm) {
        LongSessionConfirmDialog(
            selectedMinutes = selectedMinutes,
            onConfirm = {
                showLongSessionConfirm = false
                proceedStartOrPomodoro()
            },
            onDismiss = { showLongSessionConfirm = false },
        )
    }

    if (showIntentionDialog) {
        IntentionInputDialog(
            initial = intention,
            onConfirm = {
                onIntentionChange(it)
                showIntentionDialog = false
            },
            onDismiss = { showIntentionDialog = false },
        )
    }

    if (showSaveTemplateDialog) {
        SaveTemplateDialog(
            durationMinutes = selectedMinutes,
            strictLocked = pendingStrictLock,
            intention = intention,
            onConfirm = { name ->
                onSaveTemplate(name, selectedMinutes, pendingStrictLock, intention)
                showSaveTemplateDialog = false
            },
            onDismiss = { showSaveTemplateDialog = false },
        )
    }

    if (showPomodoroDialog) {
        PomodoroSetupDialog(
            onStart = { f, b, c ->
                showPomodoroDialog = false
                pendingPomodoro = Triple(f, b, c)
                proceedStartOrPomodoro()
            },
            onDismiss = { showPomodoroDialog = false },
        )
    }

    if (showEmptyBlocklistWarning) {
        EmptyBlocklistWarningDialog(
            onChooseApps = {
                showEmptyBlocklistWarning = false
                pendingPomodoro = null
                onEditEssentials()
            },
            onStartAnyway = {
                showEmptyBlocklistWarning = false
                proceedStartOrPomodoro(skipBlocklistCheck = true)
            },
            onDismiss = {
                showEmptyBlocklistWarning = false
                pendingPomodoro = null
            },
        )
    }

    if (showProtectionWarning) {
        ProtectionDisabledWarningDialog(
            onEnableProtection = {
                showProtectionWarning = false
                pendingPomodoro = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    showAccGuideSheet = true
                } else {
                    onOpenProtectionHealth()
                }
            },
            onStartTimerOnly = {
                showProtectionWarning = false
                val pomo = pendingPomodoro
                pendingPomodoro = null
                if (pomo != null) {
                    onStartPomodoro(pomo.first, pomo.second, pomo.third)
                } else {
                    launchWithPulse(selectedMinutes)
                }
            },
            onDismiss = {
                showProtectionWarning = false
                pendingPomodoro = null
            },
        )
    }

    if (showAccGuideSheet) {
        val accInSettings = remember(protectionHealth) {
            PermissionManager.isAccessibilityEnabledInSettings(context)
        }
        RestrictedPermissionGuideSheet(
            target = RestrictedGuideTarget.ACCESSIBILITY,
            isDisconnected = accInSettings && !protectionHealth.accessibilityEnabled,
            onOpenTargetSettings = { PermissionManager.openAccessibilitySettings(context) },
            onDismiss = { showAccGuideSheet = false },
        )
    }
}

@Composable
private fun DurationPresetChip(
    value: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val duration = FocusMotion.duration(FocusMotion.FAST_MS, FocusTheme.animationsEnabled)
    val bg by animateColorAsState(
        targetValue = if (selected) FocusTheme.palette.accentSoft else FocusTheme.palette.surface,
        animationSpec = tween(duration, easing = FocusMotion.Easing),
        label = "presetBg",
    )
    val stroke by animateColorAsState(
        targetValue = if (selected) FocusTheme.palette.accent else FocusTheme.palette.surfaceStroke.copy(alpha = 0.8f),
        animationSpec = tween(duration, easing = FocusMotion.Easing),
        label = "presetStroke",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
        animationSpec = tween(duration, easing = FocusMotion.Easing),
        label = "presetText",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(FocusRadius.md))
            .background(bg)
            .border(BorderStroke(1.dp, stroke), RoundedCornerShape(FocusRadius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EssentialAppIconsRow(
    packages: Set<String>,
    installedAppsRepository: InstalledAppsRepository,
) {
    val preview = remember(packages) { packages.sorted().take(4) }
    val remaining = (packages.size - preview.size).coerceAtLeast(0)

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        preview.forEach { pkg ->
            var icon by remember(pkg) {
                mutableStateOf<ImageBitmap?>(installedAppsRepository.getCachedIcon(pkg))
            }
            if (icon == null) {
                LaunchedEffect(pkg) {
                    icon = installedAppsRepository.loadIcon(pkg)
                }
            }
            val bmp = icon
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(FocusTheme.palette.surfaceElevated),
                )
            }
        }
        if (remaining > 0) {
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(FocusTheme.palette.surfaceElevated)
                    .padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$remaining",
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.textSecondary,
                )
            }
        }
    }
}
