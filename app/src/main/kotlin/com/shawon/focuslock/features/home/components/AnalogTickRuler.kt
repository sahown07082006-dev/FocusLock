package com.shawon.focuslock.features.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusTheme

@Composable
fun AnalogTickRuler(
    rulerState: LazyListState,
    selectedMinutes: Int,
    onTickTap: (Int) -> Unit,
) {
    val timeStrings = FocusTheme.strings.time
    val surface = FocusTheme.palette.surface
    val stroke = FocusTheme.palette.surfaceStroke.copy(alpha = 0.75f)
    val accent = FocusTheme.palette.accent
    val majorColor = FocusTheme.palette.textSecondary.copy(alpha = 0.75f)
    val minorColor = FocusTheme.palette.textMuted.copy(alpha = 0.4f)
    val shape = RoundedCornerShape(FocusRadius.card)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(shape)
            .background(surface)
            .border(BorderStroke(0.75.dp, stroke), shape),
        contentAlignment = Alignment.Center,
    ) {
        val tickWidth = 32.dp
        val sidePad = ((maxWidth - tickWidth) / 2).coerceAtLeast(0.dp)

        LazyRow(
            state = rulerState,
            flingBehavior = rememberSnapFlingBehavior(lazyListState = rulerState),
            contentPadding = PaddingValues(horizontal = sidePad),
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(24) { index ->
                val minutes = (index + 1) * 5
                val isMajor = minutes % 15 == 0
                val isSelected = minutes == selectedMinutes

                Column(
                    modifier = Modifier
                        .width(tickWidth)
                        .fillMaxHeight()
                        .clickable { onTickTap(minutes) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Canvas(modifier = Modifier.width(tickWidth).height(24.dp)) {
                        val x = size.width / 2f
                        val top = if (isMajor) 2.dp.toPx() else 10.dp.toPx()
                        val bottom = 21.dp.toPx()
                        drawLine(
                            color = when {
                                isSelected -> accent
                                isMajor -> majorColor
                                else -> minorColor
                            },
                            start = Offset(x, top),
                            end = Offset(x, bottom),
                            strokeWidth = if (isMajor || isSelected) 2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    if (isMajor) {
                        val compactLabel = when {
                            minutes % 60 == 0 -> "${minutes / 60}${timeStrings.unitHour}"
                            minutes < 60 -> "$minutes"
                            else -> "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
                        }
                        Text(
                            text = compactLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isSelected) accent else FocusTheme.palette.textMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(34.dp)
                .fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(surface, Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(34.dp)
                .fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(Color.Transparent, surface))),
        )

        Canvas(modifier = Modifier.width(10.dp).fillMaxHeight()) {
            val cx = size.width / 2f
            drawLine(
                color = accent,
                start = Offset(cx, 6.dp.toPx()),
                end = Offset(cx, 32.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = accent,
                radius = 2.6.dp.toPx(),
                center = Offset(cx, 6.dp.toPx()),
            )
        }
    }
}
