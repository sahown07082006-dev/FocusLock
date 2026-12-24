package com.shawon.focuslock.core.designsystem

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Single source of truth for all motion timing, easing, and transitions across FocusLock.
 * Automatically degrades to instant swaps when reduced motion is active.
 */
object FocusMotion {
    const val FAST_MS = 140
    const val NORMAL_MS = 210
    const val TRANSITION_MS = 240
    const val REVEAL_MS = 520

    val Easing = FastOutSlowInEasing

    fun duration(baseMs: Int, enabled: Boolean): Int = if (enabled) baseMs else 0

    fun tabTransition(enabled: Boolean): ContentTransform {
        val ms = duration(NORMAL_MS, enabled)
        return (fadeIn(tween(ms, easing = Easing)) + scaleIn(tween(ms, easing = Easing), initialScale = 0.985f)) togetherWith
            fadeOut(tween(duration(FAST_MS, enabled), easing = Easing))
    }

    fun drillDownTransition(goingDeeper: Boolean, enabled: Boolean): ContentTransform {
        val ms = duration(TRANSITION_MS, enabled)
        val slideOffset = { fullWidth: Int -> if (goingDeeper) fullWidth / 6 else -fullWidth / 6 }
        val exitOffset = { fullWidth: Int -> if (goingDeeper) -fullWidth / 8 else fullWidth / 6 }
        return (slideInHorizontally(tween(ms, easing = Easing), slideOffset) + fadeIn(tween(ms, easing = Easing))) togetherWith
            (slideOutHorizontally(tween(ms, easing = Easing), exitOffset) + fadeOut(tween(duration(FAST_MS, enabled), easing = Easing)))
    }

    fun revealTransition(enabled: Boolean): ContentTransform {
        val ms = duration(TRANSITION_MS, enabled)
        return (fadeIn(tween(ms, easing = Easing)) + slideInVertically(tween(ms, easing = Easing)) { it / 16 }) togetherWith
            fadeOut(tween(duration(FAST_MS, enabled), easing = Easing))
    }
}

/**
 * Lightweight expanding ring ripple bridging the active timer ring
 * into the session completion summary. Runs once and stops.
 */
@Composable
fun FocusCompletionReveal(
    accentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val animate = FocusTheme.animationsEnabled
    val rippleProgress = remember { Animatable(if (animate) 0f else 1f) }
    val contentAlpha = remember { Animatable(if (animate) 0f else 1f) }
    val contentOffset = remember { Animatable(if (animate) 20f else 0f) }

    LaunchedEffect(animate) {
        if (!animate) {
            rippleProgress.snapTo(1f)
            contentAlpha.snapTo(1f)
            contentOffset.snapTo(0f)
            return@LaunchedEffect
        }
        launch {
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = FocusMotion.REVEAL_MS, easing = FocusMotion.Easing),
            )
        }
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = FocusMotion.TRANSITION_MS + 100, delayMillis = 80, easing = FocusMotion.Easing),
            )
        }
        launch {
            contentOffset.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = FocusMotion.TRANSITION_MS + 100, delayMillis = 80, easing = FocusMotion.Easing),
            )
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (animate && rippleProgress.value < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = rippleProgress.value
                val minDim = size.minDimension
                val maxRadius = size.maxDimension * 0.72f
                val radius = (minDim * 0.28f) + (maxRadius - minDim * 0.28f) * p
                val alpha = (1f - p) * 0.34f

                drawCircle(
                    color = accentColor.copy(alpha = alpha * 0.38f),
                    radius = radius,
                )
                drawCircle(
                    color = accentColor.copy(alpha = alpha),
                    radius = radius,
                    style = Stroke(width = (10f * (1f - p * 0.65f)).dp.toPx()),
                )
                if (p > 0.14f) {
                    val p2 = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    val r2 = (minDim * 0.22f) + (maxRadius * 0.85f - minDim * 0.22f) * p2
                    drawCircle(
                        color = accentColor.copy(alpha = (1f - p2) * 0.22f),
                        radius = r2,
                        style = Stroke(width = (3f * (1f - p2 * 0.5f)).dp.toPx()),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha.value
                    translationY = contentOffset.value
                },
            content = content,
        )
    }
}

/**
 * Calm 4s-inhale / 4s-exhale breathing guide used strictly while an interactive
 * breathing prompt (such as Parachute cooldown) is open on screen.
 */
@Composable
fun FocusBreathingOrb(
    active: Boolean,
    accentColor: Color,
    size: Dp = 88.dp,
    modifier: Modifier = Modifier,
    centerContent: @Composable BoxScope.(isInhale: Boolean) -> Unit,
) {
    val animate = FocusTheme.animationsEnabled
    val scale = remember { Animatable(0.72f) }
    var isInhale by remember { mutableStateOf(true) }

    LaunchedEffect(active, animate) {
        if (!active || !animate) {
            scale.snapTo(0.85f)
            return@LaunchedEffect
        }
        while (isActive) {
            isInhale = true
            scale.animateTo(1f, animationSpec = tween(durationMillis = 4_000, easing = LinearOutSlowInEasing))
            isInhale = false
            scale.animateTo(0.68f, animationSpec = tween(durationMillis = 4_000, easing = FocusMotion.Easing))
        }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = this.size.minDimension / 2f
            drawCircle(
                color = accentColor.copy(alpha = 0.14f),
                radius = maxR,
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.26f),
                radius = maxR * scale.value,
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.72f),
                radius = maxR * scale.value,
                style = Stroke(width = 2.dp.toPx()),
            )
        }
        centerContent(isInhale)
    }
}
