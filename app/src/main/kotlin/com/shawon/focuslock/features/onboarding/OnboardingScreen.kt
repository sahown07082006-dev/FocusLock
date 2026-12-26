package com.shawon.focuslock.features.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.permissions.RestrictedGuideTarget
import com.shawon.focuslock.core.permissions.RestrictedPermissionGuideSheet
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.domain.model.FocusGoal
import com.shawon.focuslock.domain.model.ProtectionHealth

@Composable
fun OnboardingScreen(
    selectedGoal: FocusGoal,
    selectedLanguage: AppLanguage = AppLanguage.SYSTEM,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    allowedCount: Int,
    protectionHealth: ProtectionHealth,
    resumeRefreshTick: Int,
    onSelectGoal: (FocusGoal) -> Unit,
    onOpenEssentialAppsPicker: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onComplete: (startFirstSession: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val ob = strings.onboarding
    val c = strings.common
    var page by rememberSaveable { mutableIntStateOf(0) }
    var notifPromptCount by rememberSaveable { mutableIntStateOf(0) }
    var showStep4Guide by remember { mutableStateOf(false) }
    val totalPages = 6

    LaunchedEffect(resumeRefreshTick) {
        onRefreshPermissions()
    }

    LaunchedEffect(page) {
        tour?.dismissTourOnNavigation()
    }

    BackHandler(enabled = page > 0 && tour?.activeTour == null) { page -= 1 }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { onRefreshPermissions() }

    val pageTourId = when (page) {
        1 -> TourId.ONBOARDING_GOAL
        2 -> TourId.ONBOARDING_ESSENTIALS
        3 -> TourId.ONBOARDING_HOW_IT_WORKS
        4 -> TourId.ONBOARDING_PERMISSIONS
        5 -> TourId.ONBOARDING_READY
        else -> null
    }

    val motionMs = if (FocusTheme.animationsEnabled) 200 else 0

    Scaffold(
        containerColor = FocusTheme.palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FocusTheme.palette.background)
                    .statusBarsPadding()
                    .padding(horizontal = FocusSpacing.screenHorizontal, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0 until totalPages) {
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (i == page) 22.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i <= page) FocusTheme.palette.accent
                                    else FocusTheme.palette.surfaceElevated,
                                ),
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (pageTourId != null) {
                        HelpIconButton(onClick = { tour?.openHelpMenu(pageTourId) })
                    }
                    if (page < totalPages - 1) {
                        TextButton(onClick = { onComplete(false) }) {
                            Text(c.skip, color = FocusTheme.palette.textSecondary)
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FocusTheme.palette.background)
                    .navigationBarsPadding(),
            ) {
                FocusDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FocusSpacing.screenHorizontal, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val hasBlockingPerm = protectionHealth.accessibilityEnabled || protectionHealth.usageAccessGranted
                    when (page) {
                        0 -> PrimaryActionButton(text = ob.getStarted, onClick = { page = 1 })
                        totalPages - 1 -> {
                            if (hasBlockingPerm) {
                                PrimaryActionButton(
                                    text = ob.startFirstSession,
                                    icon = AppIcons.Play,
                                    onClick = { onComplete(true) },
                                )
                            } else {
                                PrimaryActionButton(
                                    text = if (strings.isBangla) "সুরক্ষা চালু করুন" else "Enable protection",
                                    icon = AppIcons.ShieldCheck,
                                    onClick = { page = 4 },
                                )
                            }
                            SecondaryActionButton(
                                text = ob.exploreApp,
                                onClick = { onComplete(false) },
                            )
                        }
                        4 -> {
                            if (hasBlockingPerm) {
                                PrimaryActionButton(
                                    text = ob.continueBtn,
                                    onClick = { page += 1 },
                                )
                                SecondaryActionButton(
                                    text = c.back,
                                    onClick = { page -= 1 },
                                )
                            } else {
                                PrimaryActionButton(
                                    text = ob.permAccAction,
                                    icon = AppIcons.ShieldCheck,
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            showStep4Guide = true
                                        } else {
                                            PermissionManager.openAccessibilitySettings(context)
                                        }
                                    },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SecondaryActionButton(
                                        text = c.back,
                                        onClick = { page -= 1 },
                                        modifier = Modifier.weight(0.75f),
                                    )
                                    SecondaryActionButton(
                                        text = if (strings.isBangla) "ব্লক ছাড়া এগোন" else "Skip for now",
                                        onClick = { page += 1 },
                                        modifier = Modifier.weight(1.25f),
                                    )
                                }
                            }
                        }
                        else -> {
                            PrimaryActionButton(
                                text = c.next,
                                onClick = { page += 1 },
                            )
                            SecondaryActionButton(
                                text = c.back,
                                onClick = { page -= 1 },
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                fadeIn(tween(motionMs)) togetherWith fadeOut(tween(motionMs))
            },
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            label = "onboardingPage",
        ) { currentPage ->
            when (currentPage) {
                0 -> WelcomePage(selectedLanguage = selectedLanguage, onSelectLanguage = onSelectLanguage)
                1 -> FocusGoalPage(selectedGoal = selectedGoal, onSelectGoal = onSelectGoal)
                2 -> EssentialAppsPage(allowedCount = allowedCount, onOpenPicker = onOpenEssentialAppsPicker)
                3 -> HowProtectionWorksPage()
                4 -> PermissionSetupPage(
                    health = protectionHealth,
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && notifPromptCount < 2) {
                            notifPromptCount += 1
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            PermissionManager.openNotificationSettings(context)
                        }
                    },
                    onOpenAccessibility = { PermissionManager.openAccessibilitySettings(context) },
                    onOpenOverlay = { PermissionManager.openOverlaySettings(context) },
                    onOpenUsageAccess = { PermissionManager.openUsageAccessSettings(context) },
                    onOpenExactAlarm = { PermissionManager.openExactAlarmSettings(context) },
                    onOpenBatteryOptimization = { PermissionManager.openBatteryOptimizationSettings(context) },
                )
                else -> ReadyPage(
                    selectedGoal = selectedGoal,
                    allowedCount = allowedCount,
                    health = protectionHealth,
                )
            }
        }
    }

    if (showStep4Guide) {
        val accInSettings = remember(protectionHealth) {
            PermissionManager.isAccessibilityEnabledInSettings(context)
        }
        RestrictedPermissionGuideSheet(
            target = RestrictedGuideTarget.ACCESSIBILITY,
            isDisconnected = accInSettings && !protectionHealth.accessibilityEnabled,
            onOpenTargetSettings = { PermissionManager.openAccessibilitySettings(context) },
            onDismiss = { showStep4Guide = false },
        )
    }
}
