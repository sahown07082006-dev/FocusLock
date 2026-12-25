package com.shawon.focuslock.features.insights

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusSegmentedControl
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.SectionHeader
import com.shawon.focuslock.core.designsystem.focusEnter
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.AutoStartTourEffect
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.FocusStatistics
import com.shawon.focuslock.domain.model.SessionRecord

@Composable
fun InsightsScreen(
    stats: FocusStatistics,
    dailyGoalMinutes: Int,
    parachuteTokens: Int,
    maxParachuteTokens: Int,
    recentSessions: List<SessionRecord>,
    showTitle: Boolean = true,
) {
    val tour = LocalTourController.current
    if (showTitle) AutoStartTourEffect(TourId.INSIGHTS)
    val strings = FocusTheme.strings
    val ins = strings.insights
    var rangeIndex by rememberSaveable { mutableIntStateOf(0) }
    val chartHistory = if (rangeIndex == 0) {
        stats.dailyHistory.takeLast(7)
    } else {
        stats.dailyHistory
    }
    val rangeTotalMs = chartHistory.sumOf { it.totalFocusedMs }
    val terminalSessions = recentSessions.filter { it.status.isTerminal }.take(15)
    val totalBlocked = recentSessions.filter { it.status.isTerminal }.sumOf { it.blockedAttempts }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
        verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
    ) {
        if (showTitle) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Progress,
                        contentDescription = null,
                        tint = FocusTheme.palette.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = ins.insightsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                }
                HelpIconButton(onClick = { tour?.openHelpMenu(TourId.INSIGHTS) })
            }
        }

        FocusSegmentedControl(
            options = listOf(ins.range7Days, ins.range14Days),
            selectedIndex = rangeIndex,
            onSelected = { rangeIndex = it },
            modifier = Modifier.tourTarget(tour, "insights_range"),
        )

        FocusCard(
            padding = FocusSpacing.lg,
            hero = true,
            modifier = Modifier.tourTarget(tour, "insights_chart").focusEnter(0),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (rangeIndex == 0) ins.last7Days else ins.last14Days,
                        style = MaterialTheme.typography.labelSmall,
                        color = FocusTheme.palette.textMuted,
                    )
                    Text(
                        text = TimeUtils.formatDurationMillisShort(rangeTotalMs, strings.time),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = FocusTheme.palette.textPrimary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot(color = FocusTheme.palette.success, label = ins.goalMet)
                    LegendDot(color = FocusTheme.palette.accent.copy(alpha = 0.50f), label = ins.focusedLegend)
                }
            }
            Spacer(Modifier.height(12.dp))
            InsightsHistoryBarChart(history = chartHistory)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .tourTarget(tour, "insights_metrics").focusEnter(1),
            verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FocusSpacing.md),
            ) {
                InsightsMetricTile(
                    label = ins.thisWeek,
                    value = TimeUtils.formatDurationMillisShort(stats.weeklyFocusedMs, strings.time),
                    modifier = Modifier.weight(1f),
                )
                InsightsMetricTile(
                    label = ins.allTime,
                    value = TimeUtils.formatDurationMillisShort(stats.totalFocusedMs, strings.time),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FocusSpacing.md),
            ) {
                InsightsMetricTile(
                    label = ins.completed,
                    value = "${stats.completedSessions}",
                    modifier = Modifier.weight(1f),
                )
                InsightsMetricTile(
                    label = ins.avgSession,
                    value = TimeUtils.formatDurationMillisShort(stats.averageSessionMs, strings.time),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (totalBlocked > 0) {
            FocusCard(padding = 14.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcons.ShieldCheck, null, tint = FocusTheme.palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(if (strings.isBangla) "মোট বিভ্রান্তি আটকানো" else "Distractions blocked", style = MaterialTheme.typography.titleMedium, color = FocusTheme.palette.textPrimary)
                    }
                    Text("$totalBlocked", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = FocusTheme.palette.accent)
                }
            }
        }

        SectionHeader(title = ins.recentSessionsCaps)

        Box(modifier = Modifier.fillMaxWidth().tourTarget(tour, "insights_recent").focusEnter(2)) {
            if (terminalSessions.isEmpty()) {
                FocusCard(padding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(FocusTheme.palette.surfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Clock,
                                contentDescription = null,
                                tint = FocusTheme.palette.textSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = ins.noSessionsYet,
                                style = MaterialTheme.typography.titleMedium,
                                color = FocusTheme.palette.textPrimary,
                            )
                            Text(
                                text = ins.noSessionsSub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FocusTheme.palette.textMuted,
                            )
                        }
                    }
                }
            } else {
                FocusCard(padding = 0.dp) {
                    Column(modifier = Modifier.padding(horizontal = FocusSpacing.lg)) {
                        terminalSessions.forEachIndexed { idx, record ->
                            InsightsSessionHistoryRow(record = record)
                            if (idx < terminalSessions.lastIndex) {
                                FocusDivider()
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(FocusSpacing.sm))
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FocusTheme.palette.textMuted,
        )
    }
}
