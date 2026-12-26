package com.shawon.focuslock.features.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusIconButton
import com.shawon.focuslock.core.designsystem.FocusProgressRing
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.focusEnter
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.AutoStartTourEffect
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.FocusStatistics

@Composable
fun ProgressScreen(
    stats: FocusStatistics,
    dailyGoalMinutes: Int,
    parachuteTokens: Int,
    maxParachuteTokens: Int,
    showTitle: Boolean = true,
    onShareTower: (() -> Unit)? = null,
) {
    val tour = LocalTourController.current
    AutoStartTourEffect(TourId.PROGRESS)
    val strings = FocusTheme.strings
    val ins = strings.insights
    val t = strings.time
    val safeGoalMinutes = dailyGoalMinutes.coerceAtLeast(1)
    val todayMinutes = (stats.todayFocusedMs / 60_000L).toInt()
    val goalProgress = (stats.todayFocusedMs.toFloat() / (safeGoalMinutes * 60_000f)).coerceIn(0f, 1f)
    val streakProgress = if (stats.longestStreakDays > 0) {
        (stats.currentStreakDays.toFloat() / stats.longestStreakDays.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val recentQualifyingDays = remember(stats.dailyHistory) {
        stats.dailyHistory.filter { it.goalMet }
    }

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
                        imageVector = AppIcons.Trophy,
                        contentDescription = null,
                        tint = FocusTheme.palette.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = ins.progressTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                }
                HelpIconButton(onClick = { tour?.openHelpMenu(TourId.PROGRESS) })
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(FocusSpacing.md),
        ) {
            FocusCard(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .tourTarget(tour, "progress_streak")
                    .focusEnter(0),
                padding = 16.dp,
                hero = true,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    FocusProgressRing(
                        progress = if (stats.currentStreakDays > 0) streakProgress.coerceAtLeast(0.12f) else 0f,
                        size = 122.dp,
                        strokeWidth = 7.dp,
                        ambientGlow = false,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = AppIcons.Trophy,
                                contentDescription = null,
                                tint = FocusTheme.palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${stats.currentStreakDays}",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = FocusTheme.palette.textPrimary,
                            )
                            Text(
                                text = ins.dayStreak,
                                style = MaterialTheme.typography.labelSmall,
                                color = FocusTheme.palette.textMuted,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .tourTarget(tour, "progress_daily_goal").focusEnter(1),
                verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
            ) {
                FocusCard(
                    modifier = Modifier.weight(1f),
                    padding = 14.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ins.dailyGoal,
                                style = MaterialTheme.typography.labelSmall,
                                color = FocusTheme.palette.textMuted,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "$todayMinutes${t.unitMin} / $safeGoalMinutes${t.unitMin}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = FocusTheme.palette.textPrimary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(FocusRadius.pill))
                                .background(
                                    if (goalProgress >= 1f) FocusTheme.palette.successSoft
                                    else FocusTheme.palette.surfaceElevated,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = if (goalProgress >= 1f) FocusTheme.palette.success else FocusTheme.palette.textMuted,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(FocusRadius.pill)),
                        color = if (goalProgress >= 1f) FocusTheme.palette.success else FocusTheme.palette.accent,
                        trackColor = FocusTheme.palette.surfaceElevated,
                    )
                }

                InsightsMetricTile(
                    label = ins.bestDay,
                    value = TimeUtils.formatDurationMillisShort(stats.bestDayMs, t),
                    subtitle = stats.bestDayKey,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tourTarget(tour, "progress_longest_parachute").focusEnter(2),
            horizontalArrangement = Arrangement.spacedBy(FocusSpacing.md),
        ) {
            InsightsMetricTile(
                label = ins.longestStreak,
                value = "${stats.longestStreakDays}${t.unitDay}",
                modifier = Modifier.weight(1f),
            )
            InsightsMetricTile(
                label = ins.parachutes,
                value = "$parachuteTokens / $maxParachuteTokens",
                modifier = Modifier.weight(1f),
            )
        }

        FocusCard(
            padding = FocusSpacing.lg,
            hero = false,
            modifier = Modifier.tourTarget(tour, "progress_tower").focusEnter(3),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ins.focusTower,
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                    Text(
                        text = "${stats.towerFloors} ${if (stats.towerFloors == 1) ins.floorOne else ins.floorMany} • ${stats.qualifyingMinutesPerDay}${t.unitMin}/${ins.perDaySlash}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onShareTower != null && stats.towerFloors > 0) {
                        FocusIconButton(
                            icon = AppIcons.Share,
                            contentDescription = if (strings.isBangla) "টাওয়ার শেয়ার" else "Share tower",
                            onClick = onShareTower,
                            size = 36.dp,
                            iconSize = 16.dp,
                            tint = FocusTheme.palette.accent,
                            containerColor = FocusTheme.palette.surfaceElevated,
                            strokeColor = FocusTheme.palette.surfaceStroke.copy(alpha = 0.7f),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(FocusRadius.md))
                            .background(FocusTheme.palette.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Tower,
                            contentDescription = null,
                            tint = FocusTheme.palette.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            InsightsTowerVisual(
                floors = stats.towerFloors,
                recentQualifyingDays = recentQualifyingDays,
                qualifyingMinutesPerDay = stats.qualifyingMinutesPerDay,
            )
        }

        Spacer(Modifier.height(FocusSpacing.sm))
    }
}
