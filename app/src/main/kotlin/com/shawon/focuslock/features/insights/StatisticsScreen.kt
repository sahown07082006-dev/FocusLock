package com.shawon.focuslock.features.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.EmptyStateView
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.SectionHeader
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.FocusStatistics
import com.shawon.focuslock.domain.model.SessionRecord

@Composable
fun StatisticsScreen(
    stats: FocusStatistics,
    recentSessions: List<SessionRecord>,
    showTitle: Boolean = true,
) {
    val terminalSessions = recentSessions.filter { it.status.isTerminal }.take(15)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
        verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
    ) {
        if (showTitle) {
            Text(
                text = "Statistics",
                style = MaterialTheme.typography.headlineMedium,
                color = FocusTheme.palette.textPrimary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FocusSpacing.md),
        ) {
            InsightsMetricTile(
                label = "This week",
                value = TimeUtils.formatDurationMillisShort(stats.weeklyFocusedMs),
                modifier = Modifier.weight(1f),
            )
            InsightsMetricTile(
                label = "All time",
                value = TimeUtils.formatDurationMillisShort(stats.totalFocusedMs),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FocusSpacing.md),
        ) {
            InsightsMetricTile(
                label = "Completed",
                value = "${stats.completedSessions}",
                modifier = Modifier.weight(1f),
            )
            InsightsMetricTile(
                label = "Avg session",
                value = TimeUtils.formatDurationMillisShort(stats.averageSessionMs),
                modifier = Modifier.weight(1f),
            )
        }

        SectionHeader(title = "LAST 14 DAYS")
        FocusCard(padding = FocusSpacing.lg) {
            InsightsHistoryBarChart(history = stats.dailyHistory)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stats.dailyHistory.firstOrNull()?.dayKey?.takeLast(5).orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.textMuted,
                )
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.textMuted,
                )
            }
        }

        SectionHeader(title = "RECENT SESSIONS")
        if (terminalSessions.isEmpty()) {
            EmptyStateView(
                icon = AppIcons.Clock,
                title = "No sessions yet",
                subtitle = "Completed sessions will appear here.",
            )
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
        Spacer(Modifier.height(FocusSpacing.sm))
    }
}
