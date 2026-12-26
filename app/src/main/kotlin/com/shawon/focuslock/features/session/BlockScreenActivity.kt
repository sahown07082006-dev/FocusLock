package com.shawon.focuslock.features.session

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.MainActivity
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusAmbientHalo
import com.shawon.focuslock.core.designsystem.FocusLockTheme
import com.shawon.focuslock.core.designsystem.FocusProgressRing
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.time.TimeUtils

class BlockScreenActivity : ComponentActivity() {

    private var pendingHomeExit = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val container = (application as FocusLockApp).container
        container.blockingController.dismissOverlay()

        setContent {
            val prefs by container.preferencesStore.preferences.collectAsState()
            val session by container.sessionCoordinator.state.collectAsState()
            val health by container.protectionStatusManager.health.collectAsState()
            val blocking by container.blockingController.state.collectAsState()

            LaunchedEffect(session.isRunning, session.lastCompletedRecord) {
                if (!session.isRunning && session.lastCompletedRecord != null) {
                    val open = Intent(this@BlockScreenActivity, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(open)
                    finish()
                }
            }

            FocusLockTheme(themeMode = prefs.themeMode, animationsEnabled = prefs.animationsEnabled, appLanguage = prefs.language) {
                val strings = FocusTheme.strings
                val ss = strings.session
                val c = strings.common
                BackHandler {
                    pendingHomeExit = true
                    container.blockingController.dismissOverlay()
                    val home = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    }
                    startActivity(home)
                }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = FocusTheme.palette.background,
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = FocusSpacing.xl, vertical = FocusSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        StatusPill(
                            label = if (health.status.isFullyProtected) ss.sessionProtected else health.headline,
                            tint = if (health.status.isFullyProtected) FocusTheme.palette.accent else FocusTheme.palette.warning,
                            background = if (health.status.isFullyProtected) FocusTheme.palette.accentSoft else FocusTheme.palette.warningSoft,
                            icon = if (health.status.isFullyProtected) AppIcons.ShieldCheck else AppIcons.Warning,
                        )
                        Spacer(Modifier.height(FocusSpacing.xl))
                        Text(
                            text = ss.choseToFocus,
                            style = MaterialTheme.typography.headlineMedium,
                            color = FocusTheme.palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(FocusSpacing.xs))
                        val activeGoal = session.record?.intention
                        Text(
                            text = if (!activeGoal.isNullOrBlank()) activeGoal else ss.sessionRunning,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (!activeGoal.isNullOrBlank()) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (blocking.blockedAttemptCount > 0) {
                            Spacer(Modifier.height(8.dp))
                            StatusPill(
                                label = if (strings.isBangla) "চেষ্টা #${blocking.blockedAttemptCount}" else "Attempt #${blocking.blockedAttemptCount}",
                                tint = FocusTheme.palette.textSecondary,
                                background = FocusTheme.palette.surfaceElevated,
                                icon = AppIcons.ShieldCheck,
                            )
                        }
                        Spacer(Modifier.height(FocusSpacing.xxl))

                        val remaining = if (session.isRunning) session.remainingMillis else 0L
                        Box(contentAlignment = Alignment.Center) {
                        FocusAmbientHalo(active = true, color = FocusTheme.palette.accent, size = 266.dp)
                        FocusProgressRing(
                            progress = session.progress,
                            size = 228.dp,
                            strokeWidth = 9.dp,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = AppIcons.Leaf,
                                    contentDescription = null,
                                    tint = FocusTheme.palette.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = TimeUtils.formatCountdown(remaining),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = FocusTheme.palette.textPrimary,
                                )
                                Text(
                                    text = c.remaining,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FocusTheme.palette.textMuted,
                                )
                            }
                        }

                        }
                        Spacer(Modifier.height(FocusSpacing.xxl))
                        PrimaryActionButton(
                            text = ss.returnToApp,
                            icon = AppIcons.Shield,
                            onClick = {
                                val open = Intent(this@BlockScreenActivity, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                                startActivity(open)
                                finish()
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        SecondaryActionButton(
                            text = ss.homeScreen,
                            onClick = {
                                pendingHomeExit = true
                                container.blockingController.dismissOverlay()
                                val home = Intent(Intent.ACTION_MAIN).apply {
                                    addCategory(Intent.CATEGORY_HOME)
                                    addFlags(
                                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
                                    )
                                }
                                startActivity(home)
                                window.decorView.postDelayed({
                                    if (!isFinishing && !isDestroyed) finish()
                                }, 260L)
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        pendingHomeExit = false
        (application as? FocusLockApp)?.container?.let { container ->
            container.blockingController.dismissOverlay()
            container.sessionCoordinator.syncOnResume()
        }
    }

    override fun onStop() {
        super.onStop()
        if (pendingHomeExit && !isFinishing) {
            finish()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingHomeExit = false
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
        const val EXTRA_REMAINING_MS = "extra_remaining_ms"
    }
}
