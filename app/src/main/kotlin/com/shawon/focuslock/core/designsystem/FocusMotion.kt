package com.shawon.focuslock.core.designsystem

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object FocusMotion {
    const val FAST_MS = 140
    const val NORMAL_MS = 210
    const val TRANSITION_MS = 240
    const val REVEAL_MS = 520

    val Easing = FastOutSlowInEasing

    val SpringSnappy = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow,
    )

    val SpringDpSnappy = spring<Dp>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow,
    )

    val SpringGentle = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = Spring.StiffnessLow,
    )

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

fun Modifier.focusEnter(index: Int = 0): Modifier = composed {
    val animate = FocusTheme.animationsEnabled
    val alpha = remember { Animatable(if (animate) 0f else 1f) }
    val offsetY = remember { Animatable(if (animate) 22f else 0f) }

    LaunchedEffect(animate) {
        if (!animate) {
            alpha.snapTo(1f)
            offsetY.snapTo(0f)
            return@LaunchedEffect
        }
        val stagger = (index.coerceIn(0, 6) * 32L)
        if (stagger > 0L) delay(stagger)
        launch { alpha.animateTo(1f, tween(FocusMotion.NORMAL_MS, easing = FocusMotion.Easing)) }
        launch { offsetY.animateTo(0f, FocusMotion.SpringSnappy) }
    }

    this.graphicsLayer {
        this.alpha = alpha.value
        this.translationY = offsetY.value
    }
}

@Composable
fun FocusAmbientHalo(
    active: Boolean,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val animate = FocusTheme.animationsEnabled
    val pulse = if (active && animate) {
        val infinite = rememberInfiniteTransition(label = "ambientHalo")
        val p by infinite.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(3_600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "haloScale",
        )
        p
    } else {
        0.95f
    }
    val glowAlpha = if (active) 0.14f else 0.06f
    Canvas(modifier = modifier.size(size)) {
        val radius = (this.size.minDimension / 2f) * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = glowAlpha), color.copy(alpha = glowAlpha * 0.25f), Color.Transparent),
                center = center,
                radius = radius.coerceAtLeast(1f),
            ),
            radius = radius.coerceAtLeast(1f),
            center = center,
        )
    }
}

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
        launch { rippleProgress.animateTo(1f, tween(FocusMotion.REVEAL_MS, easing = FocusMotion.Easing)) }
        launch { contentAlpha.animateTo(1f, tween(FocusMotion.TRANSITION_MS + 100, delayMillis = 80, easing = FocusMotion.Easing)) }
        launch { contentOffset.animateTo(0f, tween(FocusMotion.TRANSITION_MS + 100, delayMillis = 80, easing = FocusMotion.Easing)) }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (animate && rippleProgress.value < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = rippleProgress.value
                val minDim = size.minDimension
                val maxRadius = size.maxDimension * 0.72f
                val radius = (minDim * 0.28f) + (maxRadius - minDim * 0.28f) * p
                val alpha = (1f - p) * 0.34f
                drawCircle(color = accentColor.copy(alpha = alpha * 0.38f), radius = radius)
                drawCircle(color = accentColor.copy(alpha = alpha), radius = radius, style = Stroke(width = (10f * (1f - p * 0.65f)).dp.toPx()))
                if (p > 0.14f) {
                    val p2 = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    val r2 = (minDim * 0.22f) + (maxRadius * 0.85f - minDim * 0.22f) * p2
                    drawCircle(color = accentColor.copy(alpha = (1f - p2) * 0.22f), radius = r2, style = Stroke(width = (3f * (1f - p2 * 0.5f)).dp.toPx()))
                }
            }
        }
        Box(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = contentAlpha.value
                translationY = contentOffset.value
            },
            content = content,
        )
    }
}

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
            scale.animateTo(1f, tween(4_000, easing = LinearOutSlowInEasing))
            isInhale = false
            scale.animateTo(0.68f, tween(4_000, easing = FocusMotion.Easing))
        }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = this.size.minDimension / 2f
            drawCircle(color = accentColor.copy(alpha = 0.14f), radius = maxR)
            drawCircle(color = accentColor.copy(alpha = 0.26f), radius = maxR * scale.value)
            drawCircle(color = accentColor.copy(alpha = 0.72f), radius = maxR * scale.value, style = Stroke(width = 2.dp.toPx()))
        }
        centerContent(isInhale)
    }
}
