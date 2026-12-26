package com.shawon.focuslock.features.session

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusAmbientHalo
import com.shawon.focuslock.core.designsystem.FocusBreathingOrb
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusCompletionReveal
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusIconButton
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
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.ActiveSessionSnapshot
import com.shawon.focuslock.domain.model.ProtectionHealth
import com.shawon.focuslock.domain.model.SessionExitReason
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow


@Composable
fun ActiveSessionScreen(
    snapshotFlow: StateFlow<ActiveSessionSnapshot>,
    plannedEndWallMs: Long,
    extensionsUsedToday: Int,
    startError: String?,
    interruptionNotice: String?,
    protectionHealth: ProtectionHealth,
    parachuteTokens: Int,
    extensionMinutes: Int,
    dailyExtensionLimit: Int,
    strictModeEnabled: Boolean = false,
    exitCooldownSeconds: Int = 15,
    blockedAttempts: Int = 0,
    intention: String? = null,
    onLockStrictNow: (() -> Unit)? = null,
    flashlightAvailable: Boolean = false,
    flashlightOn: Boolean = false,
    onToggleFlashlight: () -> Unit = {},
    onExtendSession: () -> Unit,
    onConfirmParachuteExit: () -> Unit,
    onOpenProtectionHealth: () -> Unit,
) {
    val tour = LocalTourController.current
    AutoStartTourEffect(TourId.ACTIVE_SESSION, delayMs = 450L)
    val strings = FocusTheme.strings
    val ss = strings.session
    val c = strings.common
    val extensionsRemaining = (dailyExtensionLimit - extensionsUsedToday).coerceAtLeast(0)
    var showParachuteDialog by remember { mutableStateOf(false) }
    var showLockStrictDialog by remember { mutableStateOf(false) }
    var isSubmittingExit by remember { mutableStateOf(false) }
    LaunchedEffect(isSubmittingExit) {
        if (isSubmittingExit) {
            delay(2_500L)
            isSubmittingExit = false
        }
    }
    var cooldownRemaining by remember { mutableIntStateOf(exitCooldownSeconds.coerceIn(0, 60)) }

    LaunchedEffect(showParachuteDialog, exitCooldownSeconds) {
        if (showParachuteDialog) {
            cooldownRemaining = exitCooldownSeconds.coerceIn(0, 60)
            while (cooldownRemaining > 0) {
                delay(1_000L)
                cooldownRemaining -= 1
            }
        }
    }

    val endsAtLabel = remember(plannedEndWallMs, strings.isBangla) {
        val isMultiDay = (plannedEndWallMs - System.currentTimeMillis()) > 16 * 3600_000L
        val pattern = if (isMultiDay) "EEE, h:mm a" else "h:mm a"
        TimeUtils.formatDateWithAsciiDigits(plannedEndWallMs, pattern, strings.isBangla)
    }

    val topPillLabel = when {
        strictModeEnabled -> ss.strictMode
        protectionHealth.status.isFullyProtected -> ss.protectedPill
        else -> protectionHealth.headline
    }
    val topPillTint = when {
        !protectionHealth.status.isFullyProtected -> FocusTheme.palette.warning
        strictModeEnabled -> FocusTheme.palette.accent
        else -> FocusTheme.palette.success
    }
    val topPillBg = when {
        !protectionHealth.status.isFullyProtected -> FocusTheme.palette.warningSoft
        strictModeEnabled -> FocusTheme.palette.accentSoft
        else -> FocusTheme.palette.successSoft
    }
    val topPillIcon = when {
        !protectionHealth.status.isFullyProtected -> AppIcons.Warning
        strictModeEnabled -> AppIcons.Lock
        else -> AppIcons.ShieldCheck
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    label = topPillLabel,
                    tint = topPillTint,
                    background = topPillBg,
                    icon = topPillIcon,
                    onClick = onOpenProtectionHealth,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .tourTarget(tour, "session_status_pill"),
                )
                if (flashlightAvailable) {
                    FocusIconButton(
                        icon = AppIcons.Flashlight,
                        contentDescription = if (flashlightOn) ss.torchOn else ss.torch,
                        onClick = onToggleFlashlight,
                        size = 34.dp,
                        iconSize = 17.dp,
                        tint = if (flashlightOn) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
                        containerColor = if (flashlightOn) FocusTheme.palette.accentSoft else FocusTheme.palette.surface,
                        strokeColor = if (flashlightOn) FocusTheme.palette.accent.copy(alpha = 0.45f) else FocusTheme.palette.surfaceStroke.copy(alpha = 0.8f),
                        modifier = Modifier.tourTarget(tour, "session_torch_pill"),
                    )
                }
                HelpIconButton(onClick = { tour?.openHelpMenu(TourId.ACTIVE_SESSION) })
            }

            if (!interruptionNotice.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                StatusPill(
                    label = interruptionNotice,
                    tint = FocusTheme.palette.warning,
                    background = FocusTheme.palette.warningSoft,
                    icon = AppIcons.Info,
                )
            }
            if (!startError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = startError,
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.warning,
                    textAlign = TextAlign.Center,
                )
            }
        }

        SessionCountdownLeaf(
            snapshotFlow = snapshotFlow,
            endsAtLabel = endsAtLabel,
            isFullyProtected = protectionHealth.status.isFullyProtected,
            strictModeEnabled = strictModeEnabled,
            intention = intention,
            blockedAttempts = blockedAttempts,
            timerModifier = Modifier.tourTarget(tour, "session_timer_ring"),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .tourTarget(tour, "session_actions"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (dailyExtensionLimit > 0) {
                SecondaryActionButton(
                    text = if (extensionsRemaining > 0) {
                        "${ss.extendPrefix} +$extensionMinutes${strings.time.unitMin} ($extensionsRemaining ${ss.leftWord})"
                    } else {
                        ss.extensionLimitReached
                    },
                    icon = AppIcons.Plus,
                    enabled = extensionsRemaining > 0,
                    onClick = onExtendSession,
                )
            }
            if (strictModeEnabled) {
                FocusCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppIcons.Lock,
                            contentDescription = null,
                            tint = FocusTheme.palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ss.exitLockedStrict,
                            style = MaterialTheme.typography.labelLarge,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }
            } else {
                if (onLockStrictNow != null) {
                    SecondaryActionButton(
                        text = if (strings.isBangla) "এই সেশন কঠোর মোডে লক করুন" else "Lock Strict Mode",
                        icon = AppIcons.Lock,
                        contentColor = FocusTheme.palette.accent,
                        containerColor = FocusTheme.palette.accentSoft.copy(alpha = 0.55f),
                        onClick = { showLockStrictDialog = true },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(
                        enabled = parachuteTokens > 0 && !isSubmittingExit,
                        onClick = { showParachuteDialog = true },
                    ) {
                        Icon(
                            imageVector = AppIcons.Parachute,
                            contentDescription = null,
                            tint = if (parachuteTokens > 0) FocusTheme.palette.danger.copy(alpha = 0.9f) else FocusTheme.palette.textMuted,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${ss.emergencyExit} ($parachuteTokens ${ss.leftWord})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (parachuteTokens > 0) FocusTheme.palette.danger.copy(alpha = 0.9f) else FocusTheme.palette.textMuted,
                        )
                    }
                }
            }
        }
    }

    if (showLockStrictDialog && onLockStrictNow != null) {
        AlertDialog(
            onDismissRequest = { showLockStrictDialog = false },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Text(
                    text = if (strings.isBangla) "কঠোর মোডে লক করবেন?" else "Lock Strict Mode?",
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            },
            text = {
                Text(
                    text = if (strings.isBangla) {
                        "এই সেশনটি শেষ না হওয়া পর্যন্ত জরুরি প্রস্থান লক হয়ে যাবে। এটি আর বাতিল করা যাবে না।"
                    } else {
                        "Emergency exit will be disabled until this session finishes. This cannot be undone."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLockStrictDialog = false
                    onLockStrictNow()
                }) {
                    Text(if (strings.isBangla) "লক করুন" else "Lock", color = FocusTheme.palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLockStrictDialog = false }) {
                    Text(c.cancel, color = FocusTheme.palette.textSecondary)
                }
            },
        )
    }

    if (showParachuteDialog) {
        val ready = cooldownRemaining <= 0 && !isSubmittingExit && parachuteTokens > 0
        AlertDialog(
            onDismissRequest = { showParachuteDialog = false },
            shape = RoundedCornerShape(FocusRadius.modal),
            containerColor = FocusTheme.palette.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Parachute,
                        contentDescription = null,
                        tint = FocusTheme.palette.danger,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = ss.emergencyExit,
                        style = MaterialTheme.typography.titleLarge,
                        color = FocusTheme.palette.textPrimary,
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (cooldownRemaining > 0) {
                        Spacer(Modifier.height(4.dp))
                        FocusBreathingOrb(
                            active = true,
                            accentColor = FocusTheme.palette.accent,
                            size = 96.dp,
                        ) { isInhale ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${cooldownRemaining}s",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                    color = FocusTheme.palette.textPrimary,
                                )
                                Text(
                                    text = if (isInhale) ss.inhale else ss.exhale,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FocusTheme.palette.accent,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "$parachuteTokens ${ss.breathPromptSuffix}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FocusTheme.palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Text(
                            text = ss.parachuteConfirmBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = ready,
                    onClick = {
                        if (ready) {
                            isSubmittingExit = true
                            showParachuteDialog = false
                            onConfirmParachuteExit()
                        }
                    },
                ) {
                    Text(
                        text = if (cooldownRemaining > 0) "${ss.waitPrefix} (${cooldownRemaining}${strings.time.unitSec})" else ss.endSession,
                        color = if (ready) FocusTheme.palette.danger else FocusTheme.palette.textMuted,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showParachuteDialog = false }) {
                    Text(ss.keepFocusing, color = FocusTheme.palette.accent)
                }
            },
        )
    }
}

@Composable
private fun SessionCountdownLeaf(
    snapshotFlow: StateFlow<ActiveSessionSnapshot>,
    endsAtLabel: String,
    isFullyProtected: Boolean,
    strictModeEnabled: Boolean = false,
    intention: String? = null,
    blockedAttempts: Int = 0,
    timerModifier: Modifier = Modifier,
) {
    val snapshot by snapshotFlow.collectAsState()
    val ss = FocusTheme.strings.session
    val countdownText = TimeUtils.formatCountdown(snapshot.remainingMillis)
    val countdownStyle = if (countdownText.length > 7) {
        MaterialTheme.typography.displayMedium
    } else {
        MaterialTheme.typography.displayLarge
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val haloColor = when {
            !isFullyProtected -> FocusTheme.palette.warning
            strictModeEnabled -> FocusTheme.palette.warning.copy(alpha = 0.85f)
            else -> FocusTheme.palette.accent
        }
        Box(contentAlignment = Alignment.Center) {
        FocusAmbientHalo(active = true, color = haloColor, size = 316.dp, pulse = true)
        FocusProgressRing(
            progress = snapshot.progress,
            size = 276.dp,
            strokeWidth = 10.dp,
            indicatorColor = if (isFullyProtected) FocusTheme.palette.accent else FocusTheme.palette.warning,
            modifier = timerModifier,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = AppIcons.Leaf,
                    contentDescription = null,
                    tint = if (isFullyProtected) FocusTheme.palette.accent else FocusTheme.palette.warning,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = countdownText,
                    style = countdownStyle,
                    color = FocusTheme.palette.textPrimary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${ss.endsPrefix} $endsAtLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.textMuted,
                )
            }
        }

        }

        Spacer(Modifier.height(FocusSpacing.xl))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FocusSpacing.xl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.75.dp,
                color = FocusTheme.palette.surfaceStroke,
            )
            Text(
                text = ss.stayFocused,
                style = MaterialTheme.typography.labelLarge,
                color = FocusTheme.palette.textSecondary,
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.75.dp,
                color = FocusTheme.palette.surfaceStroke,
            )
        }
        if (!intention.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = intention,
                style = MaterialTheme.typography.titleMedium,
                color = FocusTheme.palette.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = FocusSpacing.xl),
            )
        }
        if (blockedAttempts > 0) {
            Spacer(Modifier.height(10.dp))
            StatusPill(
                label = if (FocusTheme.strings.isBangla) "$blockedAttempts বার বিভ্রান্তি আটকানো" else "$blockedAttempts blocked",
                tint = FocusTheme.palette.accent,
                background = FocusTheme.palette.accentSoft,
                icon = AppIcons.ShieldCheck,
            )
        }
    }
}

@Composable
fun SessionCompletionScreen(
    record: SessionRecord,
    onShareCard: (() -> Unit)? = null,
    onDone: () -> Unit,
) {
    val strings = FocusTheme.strings
    val ss = strings.session
    val completed = record.status == SessionStatus.COMPLETED
    val title = when (record.exitReason) {
        SessionExitReason.COMPLETED -> ss.sessionComplete
        SessionExitReason.PARACHUTE -> ss.emergencyExitUsed
        SessionExitReason.SYSTEM_INTERRUPTION -> ss.sessionInterrupted
        else -> ss.sessionEnded
    }
    val rippleColor = if (completed) FocusTheme.palette.accent else FocusTheme.palette.warning

    FocusCompletionReveal(accentColor = rippleColor) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            StatusPill(
                label = if (completed) ss.completedBadge else ss.endedEarlyBadge,
                tint = if (completed) FocusTheme.palette.success else FocusTheme.palette.warning,
                background = if (completed) FocusTheme.palette.successSoft else FocusTheme.palette.warningSoft,
                icon = if (completed) AppIcons.Check else AppIcons.Info,
            )
            Spacer(Modifier.height(FocusSpacing.xl))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = FocusTheme.palette.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(FocusSpacing.sm))
            Text(
                text = TimeUtils.formatDurationMillisShort(record.actualElapsedMs, strings.time),
                style = MaterialTheme.typography.displayMedium,
                color = FocusTheme.palette.accent,
            )
            Spacer(Modifier.height(FocusSpacing.xl))
            FocusCard(padding = FocusSpacing.lg) {
                CompletionRow(ss.focusedLabel, TimeUtils.formatDurationMillisShort(record.actualElapsedMs, strings.time))
                Spacer(Modifier.height(10.dp))
                FocusDivider()
                Spacer(Modifier.height(10.dp))
                CompletionRow(ss.plannedLabel, TimeUtils.formatDurationMillisShort(record.plannedDurationMs, strings.time))
                if (record.extensionCount > 0) {
                    Spacer(Modifier.height(10.dp))
                    FocusDivider()
                    Spacer(Modifier.height(10.dp))
                    CompletionRow(ss.extensionsLabel, "${record.extensionCount}")
                }
                if (!record.intention.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    FocusDivider()
                    Spacer(Modifier.height(10.dp))
                    CompletionRow(
                        if (strings.isBangla) "লক্ষ্য" else "Goal",
                        record.intention,
                    )
                }
                if (record.blockedAttempts > 0) {
                    Spacer(Modifier.height(10.dp))
                    FocusDivider()
                    Spacer(Modifier.height(10.dp))
                    CompletionRow(
                        if (strings.isBangla) "বিভ্রান্তি আটকানো" else "Distractions blocked",
                        "${record.blockedAttempts}",
                    )
                }
            }
            Spacer(Modifier.height(FocusSpacing.xxl))
            PrimaryActionButton(text = strings.common.done, onClick = onDone)
            if (onShareCard != null) {
                Spacer(Modifier.height(10.dp))
                SecondaryActionButton(
                    text = if (strings.isBangla) "ফটো কার্ড শেয়ার করুন" else "Share photo card",
                    icon = AppIcons.Share,
                    onClick = onShareCard,
                )
            }
        }
    }
}

@Composable
private fun CompletionRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = FocusTheme.palette.textPrimary,
        )
    }
}
