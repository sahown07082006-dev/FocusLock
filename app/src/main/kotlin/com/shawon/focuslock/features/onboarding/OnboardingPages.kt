package com.shawon.focuslock.features.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusListRow
import com.shawon.focuslock.core.designsystem.FocusLockBrandMark
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSegmentedControl
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.i18n.OnboardingStrings
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.domain.model.FocusGoal
import com.shawon.focuslock.domain.model.ProtectionHealth

@Composable
fun WelcomePage(
    selectedLanguage: AppLanguage = AppLanguage.SYSTEM,
    onSelectLanguage: (AppLanguage) -> Unit = {},
) {
    val strings = FocusTheme.strings
    val ob = strings.onboarding
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = FocusSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(FocusRadius.modal))
                .background(FocusTheme.palette.surface)
                .border(
                    BorderStroke(0.75.dp, FocusTheme.palette.surfaceStroke),
                    RoundedCornerShape(FocusRadius.modal),
                ),
            contentAlignment = Alignment.Center,
        ) {
            FocusLockBrandMark(size = 46.dp)
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = ob.welcomeTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = FocusTheme.palette.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = ob.welcomeSub,
            style = MaterialTheme.typography.bodyLarge,
            color = FocusTheme.palette.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Text(
            text = "ভাষা / Language",
            style = MaterialTheme.typography.labelMedium,
            color = FocusTheme.palette.textMuted,
        )
        Spacer(Modifier.height(8.dp))
        FocusSegmentedControl(
            options = listOf("বাংলা", "English"),
            selectedIndex = if (strings.isBangla) 0 else 1,
            onSelected = { idx ->
                onSelectLanguage(if (idx == 0) AppLanguage.BANGLA else AppLanguage.ENGLISH)
            },
            modifier = Modifier.fillMaxWidth(0.76f),
        )
    }
}

@Composable
fun FocusGoalPage(
    selectedGoal: FocusGoal,
    onSelectGoal: (FocusGoal) -> Unit,
) {
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val ob = strings.onboarding
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
    ) {
        Text(
            text = ob.goalTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = FocusTheme.palette.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = ob.goalSub,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )
        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier.fillMaxWidth().tourTarget(tour, "onboard_goal_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FocusGoal.entries.forEach { goal ->
                val isSelected = goal == selectedGoal
                val shape = RoundedCornerShape(FocusRadius.card)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(
                            if (isSelected) FocusTheme.palette.accentSoft
                            else FocusTheme.palette.surface,
                        )
                        .border(
                            BorderStroke(
                                width = if (isSelected) 1.dp else 0.75.dp,
                                color = if (isSelected) FocusTheme.palette.accent else FocusTheme.palette.surfaceStroke,
                            ),
                            shape = shape,
                        )
                        .clickable { onSelectGoal(goal) }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = goal.localizedLabel(ob),
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = TimeUtils.formatDurationMinutes(goal.suggestedMinutes, strings.time),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) FocusTheme.palette.accent else FocusTheme.palette.textMuted,
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = strings.picker.selectedCd,
                                tint = FocusTheme.palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EssentialAppsPage(
    allowedCount: Int,
    onOpenPicker: () -> Unit,
) {
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val ob = strings.onboarding
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
    ) {
        Text(
            text = ob.essentialsTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = FocusTheme.palette.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = ob.essentialsSub,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )
        Spacer(Modifier.height(22.dp))
        FocusCard(
            padding = 0.dp,
            modifier = Modifier.tourTarget(tour, "onboard_essentials_card"),
        ) {
            FocusListRow(
                title = ob.chooseApps,
                icon = AppIcons.Grid,
                onClick = onOpenPicker,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (allowedCount == 0) strings.common.none else "$allowedCount ${strings.picker.selectedSuffix}",
                            style = MaterialTheme.typography.labelMedium,
                            color = FocusTheme.palette.textSecondary,
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = FocusTheme.palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
            )
        }
    }
}

@Composable
fun HowProtectionWorksPage() {
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val ob = strings.onboarding
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = ob.howTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = FocusTheme.palette.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        FocusCard(
            padding = 0.dp,
            modifier = Modifier.tourTarget(tour, "onboard_how_card"),
        ) {
            InfoLine(
                icon = AppIcons.Shield,
                title = ob.howPrivateTitle,
                body = ob.howPrivateBody,
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            InfoLine(
                icon = AppIcons.Parachute,
                title = ob.howParachuteTitle,
                body = ob.howParachuteBody,
            )
            FocusDivider(horizontalPadding = FocusSpacing.lg)
            InfoLine(
                icon = AppIcons.Lock,
                title = ob.howLimitsTitle,
                body = ob.howLimitsBody,
            )
        }
    }
}

@Composable
fun ReadyPage(
    selectedGoal: FocusGoal,
    allowedCount: Int,
    health: ProtectionHealth,
) {
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val ob = strings.onboarding
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        StatusPill(
            label = health.headline,
            tint = if (health.status.isFullyProtected) FocusTheme.palette.success else FocusTheme.palette.warning,
            background = if (health.status.isFullyProtected) FocusTheme.palette.successSoft else FocusTheme.palette.warningSoft,
            icon = if (health.status.isFullyProtected) AppIcons.ShieldCheck else AppIcons.Warning,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = ob.readyTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = FocusTheme.palette.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        FocusCard(
            padding = FocusSpacing.lg,
            modifier = Modifier.tourTarget(tour, "onboard_ready_summary"),
        ) {
            SummaryItem(ob.statusLabel, health.headline)
            Spacer(Modifier.height(10.dp))
            FocusDivider()
            Spacer(Modifier.height(10.dp))
            SummaryItem(ob.essentialsTitle, "$allowedCount ${strings.picker.selectedSuffix}")
            Spacer(Modifier.height(10.dp))
            FocusDivider()
            Spacer(Modifier.height(10.dp))
            SummaryItem(
                ob.startSessionLabel,
                "${selectedGoal.localizedLabel(ob)} • ${TimeUtils.formatDurationMinutes(selectedGoal.suggestedMinutes, strings.time)}",
            )
        }
    }
}

@Composable
private fun InfoLine(icon: ImageVector, title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(FocusSpacing.lg),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(FocusRadius.sm))
                .background(FocusTheme.palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FocusTheme.palette.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = FocusTheme.palette.textPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = FocusTheme.palette.textSecondary,
            )
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = FocusTheme.palette.textSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = FocusTheme.palette.textPrimary,
        )
    }
}

private fun FocusGoal.localizedLabel(ob: OnboardingStrings): String = when (this) {
    FocusGoal.STUDY -> ob.goalStudy
    FocusGoal.WORK -> ob.goalWork
    FocusGoal.READING -> ob.goalReading
    FocusGoal.SLEEP -> ob.goalSleep
    FocusGoal.PERSONAL -> ob.goalPersonal
    FocusGoal.CUSTOM -> ob.goalCustom
}
