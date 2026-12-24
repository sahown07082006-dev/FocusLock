package com.shawon.focuslock.core.guidance

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Rect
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
        contentDescription = FocusTheme.strings.common.helpCd,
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
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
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
                        text = if (isBn) "${tourId.localizedTitle(true)} সহায়তা" else "${tourId.title} Help",
                        style = MaterialTheme.typography.titleLarge,
                        color = FocusTheme.palette.textPrimary,
                    )
                }
                if (isCompleted) {
                    StatusPill(
                        label = if (isBn) "দেখা হয়েছে" else "Viewed",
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
                    title = if (isBn) "এই স্ক্রিন সম্পর্কে জানুন" else "Learn about this screen",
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
                    title = if (isBn) { if (isCompleted) "গাইডেড ট্যুর আবার দেখুন" else "গাইডেড ট্যুর শুরু করুন" } else { if (isCompleted) "Replay guided tour" else "Start guided tour" },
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
                        title = if (isBn) "স্বাগতম ট্যুর আবার দেখুন" else "Replay welcome tour",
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
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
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
                Text(if (isBn) "গাইডেড ট্যুর শুরু করুন" else "Start guided tour", color = FocusTheme.palette.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.common.close, color = FocusTheme.palette.textSecondary)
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
    val isBn = FocusTheme.strings.isBangla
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
                label = if (isBn) "এটি কী করে" else "What it does",
                body = explanation.whatItDoes,
                accentColor = FocusTheme.palette.accent,
            )

            explanation.whenOn?.let {
                ExplanationSectionCard(
                    label = if (isBn) "চালু থাকলে" else "When ON",
                    body = it,
                    accentColor = FocusTheme.palette.success,
                )
            }

            explanation.whenOff?.let {
                ExplanationSectionCard(
                    label = if (isBn) "বন্ধ থাকলে" else "When OFF",
                    body = it,
                    accentColor = FocusTheme.palette.textSecondary,
                )
            }

            explanation.requirements?.let {
                ExplanationSectionCard(
                    label = if (isBn) "প্রয়োজনীয়তা" else "Requirements",
                    body = it,
                    accentColor = FocusTheme.palette.accent,
                )
            }

            explanation.limitations?.let {
                ExplanationSectionCard(
                    label = if (isBn) "গুরুত্বপূর্ণ সীমাবদ্ধতা" else "Important limitations",
                    body = it,
                    accentColor = FocusTheme.palette.warning,
                )
            }

            Spacer(Modifier.height(4.dp))
            PrimaryActionButton(text = if (isBn) "বুঝেছি" else "Got it", onClick = onDismiss)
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

    val animate = FocusTheme.animationsEnabled
    val scrimAlpha = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(activeTour, animate) {
        if (animate) {
            scrimAlpha.snapTo(0f)
            scrimAlpha.animateTo(1f, tween(FocusMotion.NORMAL_MS, easing = FocusMotion.Easing))
        } else {
            scrimAlpha.snapTo(1f)
        }
    }

    if (activeTour == TourId.INTRO) {
        IntroTourOverlay(
            step = step,
            stepIndex = controller.currentStepIndex,
            totalSteps = totalSteps,
            forward = controller.isSteppingForward,
            scrimAlpha = scrimAlpha.value,
            onBack = { controller.previousStep() },
            onNext = { controller.nextStep() },
            onSkip = { controller.skipTour() },
            onFinish = { controller.finishTour() },
        )
        return
    }

    LaunchedEffect(activeTour, controller.currentStepIndex) {
        delay(45L)
        controller.ensureCurrentTargetVisible()
    }

    val density = LocalDensity.current
    var containerWidthPx by remember { mutableFloatStateOf(0f) }
    var containerHeightPx by remember { mutableFloatStateOf(0f) }

    val targetRect = controller.currentTargetRect()
    val placeAtBottom = targetRect == null ||
        containerHeightPx <= 0f ||
        targetRect.center.y < (containerHeightPx * 0.48f)

    val padPx = with(density) { 6.dp.toPx() }
    val cornerPx = with(density) { 16.dp.toPx() }
    val strokePx = with(density) { 2.dp.toPx() }
    val glowStrokePx = with(density) { 5.dp.toPx() }
    val accent = FocusTheme.palette.accent

    val fallbackRect = Rect(
        left = (containerWidthPx * 0.5f) - 1f,
        top = (containerHeightPx * 0.5f) - 1f,
        right = (containerWidthPx * 0.5f) + 1f,
        bottom = (containerHeightPx * 0.5f) + 1f,
    )
    val rawGoal = targetRect ?: fallbackRect
    val hasValidTarget = targetRect != null && targetRect.width > 0f && targetRect.height > 0f

    val morphSpec = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow,
    )
    val animLeft by animateFloatAsState(
        targetValue = (rawGoal.left - padPx).coerceAtLeast(0f),
        animationSpec = if (animate) morphSpec else tween(0),
        label = "spotLeft",
    )
    val animTop by animateFloatAsState(
        targetValue = (rawGoal.top - padPx).coerceAtLeast(0f),
        animationSpec = if (animate) morphSpec else tween(0),
        label = "spotTop",
    )
    val animRight by animateFloatAsState(
        targetValue = (rawGoal.right + padPx).coerceAtMost(containerWidthPx.coerceAtLeast(1f)),
        animationSpec = if (animate) morphSpec else tween(0),
        label = "spotRight",
    )
    val animBottom by animateFloatAsState(
        targetValue = (rawGoal.bottom + padPx).coerceAtMost(containerHeightPx.coerceAtLeast(1f)),
        animationSpec = if (animate) morphSpec else tween(0),
        label = "spotBottom",
    )

    val pulseAlpha = if (animate && hasValidTarget) {
        val infinite = rememberInfiniteTransition(label = "spotPulse")
        val p by infinite.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "spotPulseAlpha",
        )
        p
    } else {
        0.24f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = scrimAlpha.value }
            .onGloballyPositioned { coords ->
                containerWidthPx = coords.size.width.toFloat()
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
            drawRect(color = Color.Black.copy(alpha = 0.70f))
            if (hasValidTarget) {
                val w = (animRight - animLeft).coerceAtLeast(1f)
                val h = (animBottom - animTop).coerceAtLeast(1f)

                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animLeft, animTop),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = accent.copy(alpha = pulseAlpha),
                    topLeft = Offset(animLeft, animTop),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = glowStrokePx),
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(animLeft, animTop),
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
                tourTitle = activeTour.localizedTitle(FocusTheme.strings.isBangla),
                step = step,
                stepIndex = controller.currentStepIndex,
                totalSteps = totalSteps,
                forward = controller.isSteppingForward,
                onBack = { controller.previousStep() },
                onNext = { controller.nextStep() },
                onSkip = { controller.skipTour() },
                onFinish = { controller.finishTour() },
            )
        }
    }
}

@Composable
private fun IntroTourOverlay(
    step: TourStep,
    stepIndex: Int,
    totalSteps: Int,
    forward: Boolean,
    scrimAlpha: Float,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = scrimAlpha }
            .background(Color.Black.copy(alpha = 0.70f))
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = FocusSpacing.screenHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        TourBubbleCard(
            tourTitle = if (FocusTheme.strings.isBangla) "স্বাগতম গাইড" else "Welcome Guide",
            step = step,
            stepIndex = stepIndex,
            totalSteps = totalSteps,
            forward = forward,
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
    forward: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    val animate = FocusTheme.animationsEnabled
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
    val isFirst = stepIndex == 0
    val isLast = stepIndex >= totalSteps - 1
    val shape = RoundedCornerShape(FocusRadius.feature)
    val progressTarget = ((stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(FocusMotion.duration(FocusMotion.NORMAL_MS, animate), easing = FocusMotion.Easing),
        label = "tourProgress",
    )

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
                label = if (isBn) "${stepIndex + 1} / $totalSteps • $tourTitle" else "${stepIndex + 1} of $totalSteps • $tourTitle",
                tint = FocusTheme.palette.accent,
                background = FocusTheme.palette.accentSoft,
            )
            Text(
                text = strings.common.skip,
                style = MaterialTheme.typography.labelLarge,
                color = FocusTheme.palette.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        Spacer(Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .clip(RoundedCornerShape(FocusRadius.pill)),
            color = FocusTheme.palette.accent,
            trackColor = FocusTheme.palette.surfaceElevated,
        )

        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val ms = FocusMotion.duration(FocusMotion.NORMAL_MS, animate)
                val dir = if (forward) 1 else -1
                (slideInHorizontally(tween(ms, easing = FocusMotion.Easing)) { it / 6 * dir } +
                    fadeIn(tween(ms, easing = FocusMotion.Easing))) togetherWith
                    (slideOutHorizontally(tween(ms, easing = FocusMotion.Easing)) { -it / 6 * dir } +
                        fadeOut(tween(FocusMotion.duration(FocusMotion.FAST_MS, animate), easing = FocusMotion.Easing)))
            },
            label = "tourStepBody",
        ) { current ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = FocusTheme.palette.textPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = current.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!isFirst) {
                SecondaryActionButton(
                    text = strings.common.back,
                    onClick = onBack,
                    modifier = Modifier.weight(0.9f),
                )
            }
            PrimaryActionButton(
                text = if (isLast) strings.common.finish else strings.common.next,
                onClick = if (isLast) onFinish else onNext,
                modifier = Modifier.weight(1.2f),
            )
        }
    }
}
