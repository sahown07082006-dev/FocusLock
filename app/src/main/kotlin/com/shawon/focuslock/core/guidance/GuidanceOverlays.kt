package com.shawon.focuslock.core.guidance

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusIconButton
import com.shawon.focuslock.core.designsystem.FocusListRow
import com.shawon.focuslock.core.designsystem.FocusMotion
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill
import kotlinx.coroutines.delay

@Composable
fun HelpIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FocusIconButton(
        icon = AppIcons.Help,
        contentDescription = "Help and guided tour",
        onClick = onClick,
        size = 34.dp,
        iconSize = 18.dp,
        tint = FocusTheme.palette.textSecondary,
        containerColor = FocusTheme.palette.surface,
        strokeColor = FocusTheme.palette.surfaceStroke.copy(alpha = 0.8f),
        modifier = modifier,
    )
}

@Composable
fun SettingInfoIconButton(
    onClick: () -> Unit,
    contentDescriptionText: String = "Setting information",
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDescriptionText },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = AppIcons.Info,
            contentDescription = null,
            tint = FocusTheme.palette.textMuted,
            modifier = Modifier.size(16.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenHelpBottomSheet(
    tourId: TourId,
    isCompleted: Boolean,
    showReplayIntro: Boolean,
    onLearnScreen: () -> Unit,
    onStartTour: () -> Unit,
    onReplayIntro: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FocusTheme.palette.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Help,
                        contentDescription = null,
                        tint = FocusTheme.palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${tourId.title} Help",
                        style = MaterialTheme.typography.titleLarge,
                        color = FocusTheme.palette.textPrimary,
                    )
                }
                if (isCompleted) {
                    StatusPill(
                        label = "Viewed",
                        tint = FocusTheme.palette.success,
                        background = FocusTheme.palette.successSoft,
                        icon = AppIcons.Check,
                    )
                }
            }

            FocusCard(
                padding = 0.dp,
                containerColor = FocusTheme.palette.surfaceElevated,
            ) {
                FocusListRow(
                    title = "Learn about this screen",
                    icon = AppIcons.Info,
                    onClick = onLearnScreen,
                    trailing = {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = FocusTheme.palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                FocusDivider(horizontalPadding = FocusSpacing.lg)
                FocusListRow(
                    title = if (isCompleted) "Replay guided tour" else "Start guided tour",
                    icon = AppIcons.Play,
                    onClick = onStartTour,
                    trailing = {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = FocusTheme.palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
                if (showReplayIntro && tourId != TourId.INTRO) {
                    FocusDivider(horizontalPadding = FocusSpacing.lg)
                    FocusListRow(
                        title = "Replay welcome tour",
                        icon = AppIcons.Leaf,
                        onClick = onReplayIntro,
                        trailing = {
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = FocusTheme.palette.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(FocusSpacing.md))
        }
    }
}

@Composable
fun LearnScreenDialog(
    info: ScreenLearnInfo,
    onStartTour: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            Text(
                text = info.title,
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = info.purpose,
                    style = MaterialTheme.typography.bodyLarge,
                    color = FocusTheme.palette.textPrimary,
                )
                FocusDivider()
                info.keyPoints.forEach { point ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(FocusTheme.palette.accent),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onStartTour) {
                Text("Start guided tour", color = FocusTheme.palette.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = FocusTheme.palette.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingExplanationSheet(
    explanation: SettingExplanation,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FocusTheme.palette.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        imageVector = AppIcons.Info,
                        contentDescription = null,
                        tint = FocusTheme.palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = explanation.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
            }

            ExplanationSectionCard(
                label = "What it does",
                body = explanation.whatItDoes,
                accentColor = FocusTheme.palette.accent,
            )

            explanation.whenOn?.let {
                ExplanationSectionCard(
                    label = "When ON",
                    body = it,
                    accentColor = FocusTheme.palette.success,
                )
            }

            explanation.whenOff?.let {
                ExplanationSectionCard(
                    label = "When OFF",
                    body = it,
                    accentColor = FocusTheme.palette.textSecondary,
                )
            }

            explanation.requirements?.let {
                ExplanationSectionCard(
                    label = "Requirements",
                    body = it,
                    accentColor = FocusTheme.palette.accent,
                )
            }

            explanation.limitations?.let {
                ExplanationSectionCard(
                    label = "Important limitations",
                    body = it,
                    accentColor = FocusTheme.palette.warning,
                )
            }

            Spacer(Modifier.height(4.dp))
            PrimaryActionButton(text = "Got it", onClick = onDismiss)
            Spacer(Modifier.height(FocusSpacing.sm))
        }
    }
}

@Composable
private fun ExplanationSectionCard(
    label: String,
    body: String,
    accentColor: Color,
) {
    FocusCard(
        padding = 14.dp,
        containerColor = FocusTheme.palette.surfaceElevated,
        strokeColor = FocusTheme.palette.surfaceStroke.copy(alpha = 0.65f),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accentColor,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textPrimary,
        )
    }
}

@Composable
fun GuidedTourHostOverlay(
    controller: TourController,
) {
    val activeTour = controller.activeTour
    val step = controller.currentStep
    val totalSteps = controller.currentSteps.size

    if (activeTour == null || step == null || totalSteps == 0) return

    BackHandler {
        controller.skipTour()
    }

    if (activeTour == TourId.INTRO) {
        IntroTourOverlay(
            step = step,
            stepIndex = controller.currentStepIndex,
            totalSteps = totalSteps,
            onBack = { controller.previousStep() },
            onNext = { controller.nextStep() },
            onSkip = { controller.skipTour() },
            onFinish = { controller.finishTour() },
        )
        return
    }

    LaunchedEffect(activeTour, controller.currentStepIndex) {
        delay(40L)
        controller.ensureCurrentTargetVisible()
    }

    val animate = FocusTheme.animationsEnabled
    val density = LocalDensity.current
    var containerHeightPx by remember { mutableFloatStateOf(0f) }

    val targetRect = controller.currentTargetRect()
    val placeAtBottom = targetRect == null ||
        containerHeightPx <= 0f ||
        targetRect.center.y < (containerHeightPx * 0.48f)

    val padPx = with(density) { 6.dp.toPx() }
    val cornerPx = with(density) { 16.dp.toPx() }
    val strokePx = with(density) { 2.dp.toPx() }
    val accent = FocusTheme.palette.accent

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(FocusMotion.duration(FocusMotion.FAST_MS, animate))),
        exit = fadeOut(tween(FocusMotion.duration(FocusMotion.FAST_MS, animate))),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    containerHeightPx = coords.size.height.toFloat()
                }
                .pointerInput(Unit) {
                    detectTapGestures { }
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.68f))
                if (targetRect != null && targetRect.width > 0f && targetRect.height > 0f) {
                    val left = (targetRect.left - padPx).coerceAtLeast(0f)
                    val top = (targetRect.top - padPx).coerceAtLeast(0f)
                    val right = (targetRect.right + padPx).coerceAtMost(size.width)
                    val bottom = (targetRect.bottom + padPx).coerceAtMost(size.height)
                    val w = (right - left).coerceAtLeast(1f)
                    val h = (bottom - top).coerceAtLeast(1f)

                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        blendMode = BlendMode.Clear,
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = strokePx),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = FocusSpacing.screenHorizontal, vertical = 18.dp),
                contentAlignment = if (placeAtBottom) Alignment.BottomCenter else Alignment.TopCenter,
            ) {
                TourBubbleCard(
                    tourTitle = activeTour.title,
                    step = step,
                    stepIndex = controller.currentStepIndex,
                    totalSteps = totalSteps,
                    onBack = { controller.previousStep() },
                    onNext = { controller.nextStep() },
                    onSkip = { controller.skipTour() },
                    onFinish = { controller.finishTour() },
                )
            }
        }
    }
}

@Composable
private fun IntroTourOverlay(
    step: TourStep,
    stepIndex: Int,
    totalSteps: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = FocusSpacing.screenHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        TourBubbleCard(
            tourTitle = "Welcome Guide",
            step = step,
            stepIndex = stepIndex,
            totalSteps = totalSteps,
            onBack = onBack,
            onNext = onNext,
            onSkip = onSkip,
            onFinish = onFinish,
        )
    }
}

@Composable
private fun TourBubbleCard(
    tourTitle: String,
    step: TourStep,
    stepIndex: Int,
    totalSteps: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    val isFirst = stepIndex == 0
    val isLast = stepIndex >= totalSteps - 1
    val shape = RoundedCornerShape(FocusRadius.feature)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(FocusTheme.palette.surface)
            .border(BorderStroke(1.dp, FocusTheme.palette.surfaceStroke), shape)
            .padding(FocusSpacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                label = "${stepIndex + 1} of $totalSteps • $tourTitle",
                tint = FocusTheme.palette.accent,
                background = FocusTheme.palette.accentSoft,
            )
            Text(
                text = "Skip",
                style = MaterialTheme.typography.labelLarge,
                color = FocusTheme.palette.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = step.title,
            style = MaterialTheme.typography.titleLarge,
            color = FocusTheme.palette.textPrimary,
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = step.description,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!isFirst) {
                SecondaryActionButton(
                    text = "Back",
                    onClick = onBack,
                    modifier = Modifier.weight(0.9f),
                )
            }
            PrimaryActionButton(
                text = if (isLast) "Finish" else "Next",
                onClick = if (isLast) onFinish else onNext,
                modifier = Modifier.weight(1.2f),
            )
        }
    }
}
