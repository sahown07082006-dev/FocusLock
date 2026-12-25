package com.shawon.focuslock.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun FocusLockBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    tint: Color = FocusTheme.palette.accent,
) {
    val bgTint = FocusTheme.palette.accentSoft
    val arcTint = FocusTheme.palette.textPrimary
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.24f)
            lineTo(w * 0.86f, h * 0.49f)
            cubicTo(w * 0.86f, h * 0.72f, w * 0.70f, h * 0.87f, w * 0.50f, h * 0.93f)
            cubicTo(w * 0.30f, h * 0.87f, w * 0.14f, h * 0.72f, w * 0.14f, h * 0.49f)
            lineTo(w * 0.14f, h * 0.24f)
            close()
        }

        drawPath(path = shield, color = bgTint)
        drawPath(
            path = shield,
            color = tint,
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val arcSize = w * 0.40f
        drawArc(
            color = arcTint,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset((w - arcSize) / 2f, h * 0.50f - arcSize / 2f),
            size = Size(arcSize, arcSize),
            style = Stroke(width = w * 0.07f, cap = StrokeCap.Round),
        )
        drawCircle(
            color = tint,
            radius = w * 0.075f,
            center = Offset(w * 0.50f, h * 0.50f),
        )
    }
}
