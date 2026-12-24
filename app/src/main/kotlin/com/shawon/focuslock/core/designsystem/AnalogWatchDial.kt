package com.shawon.focuslock.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FocusProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 264.dp,
    strokeWidth: Dp = 9.dp,
    trackColor: Color = FocusTheme.palette.surfaceElevated,
    indicatorColor: Color = FocusTheme.palette.accent,
    ambientGlow: Boolean = true,
    showTicks: Boolean = false,
    showThumb: Boolean = false,
    centerContent: @Composable () -> Unit,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = FocusMotion.duration(180, FocusTheme.animationsEnabled)),
        label = "progressRing",
    )
    val inactiveTickColor = FocusTheme.palette.surfaceStroke
    val majorTickColor = FocusTheme.palette.textMuted.copy(alpha = 0.65f)
    val ringFillTint = FocusTheme.palette.surface.copy(alpha = if (FocusTheme.palette.isDark) 0.55f else 0.75f)
    val thumbCoreTint = FocusTheme.palette.background

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerRadius = this.size.minDimension / 2f
            val strokePx = strokeWidth.toPx().coerceAtLeast(3.dp.toPx())

            if (ambientGlow) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(indicatorColor.copy(alpha = 0.06f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = outerRadius,
                    ),
                )
            }

            if (showTicks) {
                val tickCount = 60
                for (i in 0 until tickCount) {
                    val fraction = i.toFloat() / tickCount.toFloat()
                    val angleRad = ((-90.0 + (i * 6.0)) * PI / 180.0)
                    val isMajor = i % 5 == 0
                    val tickLen = if (isMajor) 8.dp.toPx() else 4.dp.toPx()
                    val rEnd = outerRadius - 2.dp.toPx()
                    val rStart = rEnd - tickLen
                    val active = animated > 0f && fraction <= animated

                    drawLine(
                        color = when {
                            active -> indicatorColor
                            isMajor -> majorTickColor
                            else -> inactiveTickColor
                        },
                        start = Offset(
                            cx + (rStart * cos(angleRad)).toFloat(),
                            cy + (rStart * sin(angleRad)).toFloat(),
                        ),
                        end = Offset(
                            cx + (rEnd * cos(angleRad)).toFloat(),
                            cy + (rEnd * sin(angleRad)).toFloat(),
                        ),
                        strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            val arcInset = if (showTicks) 18.dp.toPx() else strokePx / 2f + 6.dp.toPx()
            val arcRadius = (this.size.minDimension / 2f) - arcInset

            drawCircle(
                color = ringFillTint,
                radius = arcRadius.coerceAtLeast(0f),
                center = Offset(cx, cy),
            )

            val arcSize = Size(this.size.width - arcInset * 2f, this.size.height - arcInset * 2f)
            val topLeft = Offset(arcInset, arcInset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            if (animated > 0f) {
                val sweep = (animated * 360f).coerceAtLeast(0.5f)
                drawArc(
                    color = indicatorColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )

                if (showThumb) {
                    val tipAngleRad = ((-90.0 + sweep) * PI / 180.0)
                    val tipX = cx + (arcRadius * cos(tipAngleRad)).toFloat()
                    val tipY = cy + (arcRadius * sin(tipAngleRad)).toFloat()
                    drawCircle(
                        color = indicatorColor,
                        radius = strokePx * 0.85f,
                        center = Offset(tipX, tipY),
                    )
                    drawCircle(
                        color = thumbCoreTint,
                        radius = strokePx * 0.34f,
                        center = Offset(tipX, tipY),
                    )
                }
            }
        }
        centerContent()
    }
}
