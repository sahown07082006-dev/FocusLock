package com.shawon.focuslock.features.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusMotion
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.designsystem.focusEnter
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.DailyFocusSummary
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus

@Composable
fun InsightsMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    FocusCard(modifier = modifier, padding = 14.dp) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FocusTheme.palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = FocusTheme.palette.textPrimary,
            maxLines = 1,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = FocusTheme.palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun InsightsHistoryBarChart(
    history: List<DailyFocusSummary>,
    modifier: Modifier = Modifier,
) {
    val barActive = FocusTheme.palette.accent.copy(alpha = 0.50f)
    val barGoal = FocusTheme.palette.success
    val barEmpty = FocusTheme.palette.surfaceElevated
    val selectedOutline = FocusTheme.palette.textPrimary
    val gridColor = FocusTheme.palette.surfaceStroke.copy(alpha = 0.65f)
    val maxMs = (history.maxOfOrNull { it.totalFocusedMs } ?: 0L).coerceAtLeast(30 * 60_000L)
    val hasAnyData = history.any { it.totalFocusedMs > 0L }
    val animate = FocusTheme.animationsEnabled
    val strings = FocusTheme.strings
    val ins = strings.insights

    var selectedIndex by remember(history.size) { mutableStateOf<Int?>(null) }

    val reveal = remember(history.size) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(history.size, animate) {
        if (animate) {
            reveal.snapTo(0f)
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = FocusMotion.TRANSITION_MS + 80, easing = FocusMotion.Easing),
            )
        } else {
            reveal.snapTo(1f)
        }
    }

    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }

    Column(modifier = modifier.fillMaxWidth()) {
        val selectedItem = selectedIndex?.let { history.getOrNull(it) }
        Box(modifier = Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) {
            if (selectedItem == null && hasAnyData) {
                Text(
                    text = if (strings.isBangla) "বিস্তারিত দেখতে যেকোনো বারে ট্যাপ করুন" else "Tap a bar to inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.textMuted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedItem != null,
                enter = fadeIn(tween(FocusMotion.duration(FocusMotion.FAST_MS, animate))),
                exit = fadeOut(tween(FocusMotion.duration(FocusMotion.FAST_MS, animate))),
            ) {
                selectedItem?.let { day ->
                    val niceDate = friendlyDayLabel(day.dayKey, strings.isBangla)
                    val summaryText = if (day.totalFocusedMs > 0L) {
                        val status = if (day.goalMet) ins.goalMet else "${day.completedSessions} ${ins.doneCountSuffix}"
                        "$niceDate • ${TimeUtils.formatDurationMillisShort(day.totalFocusedMs, strings.time)} • $status"
                    } else {
                        "$niceDate • 0${strings.time.unitMin}"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        StatusPill(
                            label = summaryText,
                            tint = if (day.goalMet) FocusTheme.palette.success else FocusTheme.palette.accent,
                            background = if (day.goalMet) FocusTheme.palette.successSoft else FocusTheme.palette.accentSoft,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .pointerInput(history) {
                        detectTapGestures { offset ->
                            if (history.isEmpty() || size.width <= 0) return@detectTapGestures
                            val count = history.size
                            val slotWidth = size.width.toFloat() / count.toFloat()
                            val tapped = (offset.x / slotWidth).toInt().coerceIn(0, count - 1)
                            selectedIndex = if (selectedIndex == tapped) null else tapped
                        }
                    },
            ) {
                val lines = listOf(0.12f, 0.54f, 0.96f)
                lines.forEachIndexed { idx, frac ->
                    val y = size.height * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (idx < 2) dashEffect else null,
                    )
                }

                if (history.isEmpty()) return@Canvas
                val count = history.size
                val gap = if (count <= 7) 12.dp.toPx() else 6.dp.toPx()
                val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
                val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                val baselineY = size.height * 0.96f
                val maxBarH = size.height * 0.84f

                history.forEachIndexed { index, item ->
                    val x = index * (barWidth + gap)
                    val isSelected = selectedIndex == index
                    val fraction = (item.totalFocusedMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
                    val minTrackH = 5.dp.toPx()
                    val targetBarH = if (item.totalFocusedMs <= 0L) {
                        minTrackH
                    } else {
                        (maxBarH * fraction).coerceAtLeast(10.dp.toPx())
                    }
                    val barHeight = if (item.totalFocusedMs <= 0L) {
                        minTrackH
                    } else {
                        (targetBarH * reveal.value).coerceAtLeast(minTrackH)
                    }
                    val baseColor = when {
                        item.totalFocusedMs <= 0L -> barEmpty
                        item.goalMet -> barGoal
                        else -> barActive
                    }
                    val dimFactor = if (selectedIndex != null && !isSelected) 0.45f else 1f
                    drawRoundRect(
                        color = baseColor.copy(alpha = baseColor.alpha * dimFactor),
                        topLeft = Offset(x, baselineY - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = radius,
                    )
                    if (isSelected) {
                        drawLine(
                            color = selectedOutline.copy(alpha = 0.35f),
                            start = Offset(x + barWidth / 2f, size.height * 0.06f),
                            end = Offset(x + barWidth / 2f, baselineY - barHeight - 4.dp.toPx()),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect,
                        )
                    }
                }
            }

            if (!hasAnyData && selectedItem == null) {
                Text(
                    text = ins.chartEmptyHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.textMuted,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
        }

        if (history.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                history.forEachIndexed { idx, item ->
                    val showLabel = history.size <= 7 || idx % 2 == 1 || idx == history.lastIndex || selectedIndex == idx
                    val label = if (showLabel) {
                        val cal = TimeUtils.calendarFromDayKey(item.dayKey)
                        if (history.size <= 7 && cal != null) {
                            TimeUtils.dayShortLabel(TimeUtils.currentDayOfWeekIso(cal.timeInMillis), strings.time)
                        } else {
                            item.dayKey.takeLast(2)
                        }
                    } else {
                        ""
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                selectedIndex == idx -> FocusTheme.palette.textPrimary
                                idx == history.lastIndex -> FocusTheme.palette.accent
                                else -> FocusTheme.palette.textMuted
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InsightsTowerVisual(
    floors: Int,
    recentQualifyingDays: List<DailyFocusSummary> = emptyList(),
    qualifyingMinutesPerDay: Int = 15,
) {
    val strings = FocusTheme.strings
    val ins = strings.insights
    val visibleFloors = floors.coerceIn(0, 10)
    var selectedLevel by remember(floors) { mutableStateOf<Int?>(null) }
    val recentDesc = remember(recentQualifyingDays) { recentQualifyingDays.sortedByDescending { it.dayKey } }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (visibleFloors == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(22.dp)
                    .clip(RoundedCornerShape(FocusRadius.sm))
                    .background(FocusTheme.palette.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ins.foundationReady,
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.textMuted,
                )
            }
        } else {
            for (level in visibleFloors downTo 1) {
                val actualFloorNumber = (floors - visibleFloors) + level
                val isSelected = selectedLevel == actualFloorNumber
                val widthFraction = (0.36f + ((visibleFloors - level) * 0.05f)).coerceAtMost(0.88f)
                val isTop = level == visibleFloors

                Box(
                    modifier = Modifier
                        .focusEnter(visibleFloors - level)
                        .fillMaxWidth(widthFraction)
                        .height(17.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            when {
                                isSelected -> FocusTheme.palette.success
                                isTop -> FocusTheme.palette.accent
                                else -> FocusTheme.palette.accentSoft
                            },
                        )
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    BorderStroke(1.dp, FocusTheme.palette.textPrimary.copy(alpha = 0.45f)),
                                    RoundedCornerShape(5.dp),
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clickable {
                            selectedLevel = if (isSelected) null else actualFloorNumber
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isTop && floors > 10 && !isSelected) {
                        Text(
                            text = "${ins.floorPrefix} $floors",
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.onAccent,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    } else if (!isTop && !isSelected) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 6.dp, height = 3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(FocusTheme.palette.accent.copy(alpha = 0.34f)),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(FocusRadius.pill))
                    .background(FocusTheme.palette.surfaceStroke),
            )

            selectedLevel?.let { floorNum ->
                val recentIndex = floors - floorNum
                val matchedDay = recentDesc.getOrNull(recentIndex)
                val detailLabel = if (matchedDay != null) {
                    "${ins.floorPrefix} $floorNum • ${matchedDay.dayKey} • ${TimeUtils.formatDurationMillisShort(matchedDay.totalFocusedMs, strings.time)}"
                } else {
                    "${ins.floorPrefix} $floorNum • ${ins.goalDayLabel} (${qualifyingMinutesPerDay}${strings.time.unitMin}+)"
                }
                Spacer(Modifier.height(6.dp))
                StatusPill(
                    label = detailLabel,
                    tint = FocusTheme.palette.accent,
                    background = FocusTheme.palette.accentSoft,
                )
            }
        }
    }
}

private fun friendlyDayLabel(dayKey: String, isBangla: Boolean): String {
    val today = TimeUtils.todayDayKey()
    if (dayKey == today) return if (isBangla) "আজ" else "Today"
    if (dayKey == TimeUtils.dayKeyOffset(today, -1)) return if (isBangla) "গতকাল" else "Yesterday"
    val cal = TimeUtils.calendarFromDayKey(dayKey) ?: return dayKey
    return TimeUtils.formatDateWithAsciiDigits(cal.timeInMillis, "EEE, MMM d", isBangla)
}

@Composable
fun InsightsSessionHistoryRow(record: SessionRecord) {
    val strings = FocusTheme.strings
    val ins = strings.insights
    val completed = record.status == SessionStatus.COMPLETED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!record.intention.isNullOrBlank()) {
                Text(
                    text = record.intention,
                    style = MaterialTheme.typography.labelMedium,
                    color = FocusTheme.palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = TimeUtils.formatDurationMillisShort(record.actualElapsedMs, strings.time),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = FocusTheme.palette.textPrimary,
            )
            Text(
                text = buildString {
                    append("${friendlyDayLabel(record.dayKey, strings.isBangla)} • ${TimeUtils.formatDurationMillisShort(record.plannedDurationMs, strings.time)}")
                    if (record.blockedAttempts > 0) {
                        append(if (strings.isBangla) " • ${record.blockedAttempts} ব্লক" else " • ${record.blockedAttempts} blocked")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = FocusTheme.palette.textMuted,
            )
        }
        StatusPill(
            label = when (record.status) {
                SessionStatus.COMPLETED -> ins.statusDone
                SessionStatus.CANCELLED -> if (record.usedParachute) ins.statusParachute else ins.statusEnded
                else -> ins.statusInterrupted
            },
            tint = if (completed) FocusTheme.palette.success else FocusTheme.palette.warning,
            background = if (completed) FocusTheme.palette.successSoft else FocusTheme.palette.warningSoft,
        )
    }
}
