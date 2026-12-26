package com.shawon.focuslock.features.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.admin.DeviceAdminHelper
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusListRow
import com.shawon.focuslock.core.designsystem.FocusMotion
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.FocusTopBar
import com.shawon.focuslock.core.designsystem.SectionHeader
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.share.CommunityLinks
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.AutoStartTourEffect
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.i18n.SettingsStrings
import com.shawon.focuslock.core.permissions.OemGuidanceProvider
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.core.update.AppUpdater
import androidx.compose.runtime.collectAsState
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.domain.model.ProtectionHealth
import com.shawon.focuslock.domain.model.RoutineMissedPolicy
import com.shawon.focuslock.domain.model.ThemeMode
import com.shawon.focuslock.session.UninstallLockManager
import com.shawon.focuslock.domain.model.UserPreferences
import com.shawon.focuslock.session.CommitmentLockState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class SettingsPage(val title: String, val icon: ImageVector, val tourId: TourId) {
    PROTECTION("Protection", AppIcons.ShieldCheck, TourId.SETTINGS_PROTECTION),
    STRICT_MODE("Strict Mode", AppIcons.Lock, TourId.SETTINGS_STRICT_MODE),
    FOCUS("Focus", AppIcons.Timer, TourId.SETTINGS_FOCUS),
    ROUTINES("Routines", AppIcons.Routine, TourId.SETTINGS_ROUTINES),
    APPEARANCE("Appearance", AppIcons.Palette, TourId.SETTINGS_APPEARANCE),
    PRIVACY_DATA("Privacy & Data", AppIcons.Database, TourId.SETTINGS_PRIVACY_DATA),
    ABOUT("About", AppIcons.Info, TourId.SETTINGS_ABOUT),
}

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    protectionHealth: ProtectionHealth,
    lockState: CommitmentLockState = CommitmentLockState(),
    resumeRefreshTick: Int = 0,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
    onStealthModeChanged: () -> Unit = {},
    onEditEssentials: () -> Unit,
    onRefreshHealth: () -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Result<String>,
    onDeleteAllData: () -> Unit,
    onResetTours: () -> Unit = {},
    onShareProgress: (() -> Unit)? = null,
    onShareAppCard: (() -> Unit)? = null,
    onRestartOnboarding: () -> Unit,
) {
    val context = LocalContext.current
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val st = strings.settings
    val oemGuidance = remember(strings.isBangla) { OemGuidanceProvider.getGuidance(isBangla = strings.isBangla) }
    var activePageName by rememberSaveable { mutableStateOf<String?>(null) }
    val activePage = activePageName?.let { name -> SettingsPage.entries.firstOrNull { it.name == name } }

    var adminActive by remember { mutableStateOf(false) }
    val uninstallLockUntilMs by UninstallLockManager.lockUntilWallMs.collectAsState()
    val appVersion = remember(context) { AppUpdater.currentVersionName(context) }
    var showOemDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreInput by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LaunchedEffect(resumeRefreshTick) {
        adminActive = withContext(Dispatchers.IO) { DeviceAdminHelper.isAdminActive(context) }
    }

    LaunchedEffect(activePageName) {
        tour?.dismissTourOnNavigation()
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                writer.write(onExportBackupJson())
            } ?: error("Could not open file")
        }.onSuccess {
            backupStatus = (if (strings.isBangla) "ব্যাকআপ ফাইল সেভ হয়েছে।" else "Backup file saved.") to true
        }.onFailure { err ->
            backupStatus = (err.message ?: st.invalidBackupJson) to false
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Could not read file")
            onImportBackupJson(content.trim()).getOrThrow()
        }.onSuccess { msg ->
            backupStatus = msg to true
        }.onFailure { err ->
            backupStatus = (err.message ?: st.invalidBackupJson) to false
        }
    }

    BackHandler(enabled = activePage != null && tour?.activeTour == null) {
        activePageName = null
    }

    val motionEnabled = FocusTheme.animationsEnabled

    AnimatedContent(
        targetState = activePage,
        transitionSpec = {
            FocusMotion.drillDownTransition(
                goingDeeper = targetState != null,
                enabled = motionEnabled,
            )
        },
        modifier = Modifier.fillMaxSize(),
        label = "settingsPage",
    ) { page ->
        if (page != null) {
            AutoStartTourEffect(page.tourId)
            Column(modifier = Modifier.fillMaxSize()) {
                FocusTopBar(
                    title = page.localizedTitle(st),
                    onBack = { activePageName = null },
                    trailing = {
                        HelpIconButton(
                            onClick = { tour?.openHelpMenu(page.tourId) },
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    },
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.sm),
                ) {
                    when (page) {
                        SettingsPage.PROTECTION -> ProtectionSettingsPage(
                            context = context,
                            health = protectionHealth,
                            adminActive = adminActive,
                            oemGuidance = oemGuidance,
                            onAdminDeactivated = { adminActive = false },
                            onRefreshHealth = onRefreshHealth,
                            onShowOemGuide = { showOemDialog = true },
                        )
                        SettingsPage.STRICT_MODE -> StrictModeSettingsPage(
                            prefs = prefs,
                            lockState = lockState,
                            health = protectionHealth,
                            onUpdatePrefs = onUpdatePrefs,
                            onStealthModeChanged = onStealthModeChanged,
                        )
                        SettingsPage.FOCUS -> FocusSettingsPage(
                            prefs = prefs,
                            lockState = lockState,
                            onUpdatePrefs = onUpdatePrefs,
                            onEditEssentials = onEditEssentials,
                        )
                        SettingsPage.ROUTINES -> RoutinesSettingsPage(
                            prefs = prefs,
                            onUpdatePrefs = onUpdatePrefs,
                        )
                        SettingsPage.APPEARANCE -> AppearanceSettingsPage(
                            prefs = prefs,
                            onUpdatePrefs = onUpdatePrefs,
                            onResetTours = onResetTours,
                        )
                        SettingsPage.PRIVACY_DATA -> PrivacyDataSettingsPage(
                            backupStatus = backupStatus,
                            dataLocked = lockState.isDestructiveDataLocked,
                            onCopyBackup = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("FocusLock Backup", onExportBackupJson()))
                                backupStatus = st.backupCopied to true
                            },
                            onOpenRestore = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                restoreInput = if (clip.trim().startsWith("{")) clip else ""
                                showRestoreDialog = true
                            },
                            onSaveBackupFile = {
                                exportFileLauncher.launch("focuslock-backup-${TimeUtils.todayDayKey()}.json")
                            },
                            onLoadBackupFile = {
                                importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onRestartOnboarding = onRestartOnboarding,
                            onOpenDeleteConfirm = {
                                if (!lockState.isDestructiveDataLocked) {
                                    showResetConfirm = true
                                }
                            },
                        )
                        SettingsPage.ABOUT -> AboutSettingsPage(
                            prefs = prefs,
                            resumeRefreshTick = resumeRefreshTick,
                            onUpdatePrefs = onUpdatePrefs,
                        )
                    }
                    Spacer(Modifier.height(FocusSpacing.lg))
                }
            }
        } else {
            AutoStartTourEffect(TourId.SETTINGS)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md),
                verticalArrangement = Arrangement.spacedBy(FocusSpacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Settings,
                            contentDescription = null,
                            tint = FocusTheme.palette.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.nav.settings,
                            style = MaterialTheme.typography.headlineMedium,
                            color = FocusTheme.palette.textPrimary,
                        )
                    }
                    HelpIconButton(onClick = { tour?.openHelpMenu(TourId.SETTINGS) })
                }

                FocusCard(padding = 0.dp) {
                    SettingsPage.entries.forEachIndexed { idx, item ->
                        val statusTint = if (item == SettingsPage.PROTECTION && !protectionHealth.status.isFullyProtected) {
                            FocusTheme.palette.warning
                        } else {
                            FocusTheme.palette.accent
                        }
                        val isBn = strings.isBangla
                        val rowSubtitle = when (item) {
                            SettingsPage.PROTECTION -> {
                                val uLocked = uninstallLockUntilMs > System.currentTimeMillis()
                                val base = if (protectionHealth.status.isFullyProtected) (if (isBn) "সুরক্ষা সক্রিয়" else "All clear") else protectionHealth.headline
                                if (uLocked) "$base • ${strings.common.locked}" else base
                            }
                            SettingsPage.STRICT_MODE -> when {
                                lockState.isStrictModeLocked -> st.oneWayLockActive
                                prefs.strictModeEnabled -> st.strictEmergencyExit
                                else -> if (isBn) "সাধারণ" else "Standard"
                            }
                            SettingsPage.FOCUS -> "${prefs.defaultDurationMinutes}${strings.time.unitMin} • ${st.dailyFocusGoal} ${prefs.dailyGoalMinutes}${strings.time.unitMin}"
                            SettingsPage.ROUTINES -> if (prefs.routineMissedPolicy == RoutineMissedPolicy.SKIP) st.missedSkip else st.missedResumeWindow
                            SettingsPage.APPEARANCE -> {
                                val tLabel = when (prefs.themeMode) {
                                    ThemeMode.DARK -> st.themeDark
                                    ThemeMode.LIGHT -> st.themeLight
                                    ThemeMode.SYSTEM -> st.themeSystem
                                }
                                val lLabel = when (prefs.language) {
                                    AppLanguage.SYSTEM -> st.langSystem
                                    AppLanguage.ENGLISH -> st.langEnglish
                                    AppLanguage.BANGLA -> "বাংলা"
                                }
                                "$tLabel • $lLabel"
                            }
                            SettingsPage.PRIVACY_DATA -> if (lockState.isDestructiveDataLocked) strings.common.locked else (if (isBn) "লোকাল JSON ব্যাকআপ" else "Local JSON backup")
                            SettingsPage.ABOUT -> "v$appVersion"
                        }
                        FocusListRow(
                            title = item.localizedTitle(st),
                            subtitle = rowSubtitle,
                            icon = item.icon,
                            iconTint = statusTint,
                            onClick = { activePageName = item.name },
                            modifier = Modifier.tourTarget(tour, "settings_row_${item.name}"),
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (item == SettingsPage.STRICT_MODE && lockState.isStrictModeLocked) {
                                        StatusPill(
                                            label = strings.common.locked,
                                            tint = FocusTheme.palette.accent,
                                            background = FocusTheme.palette.accentSoft,
                                            icon = AppIcons.Lock,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Icon(
                                        imageVector = AppIcons.ChevronRight,
                                        contentDescription = null,
                                        tint = FocusTheme.palette.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                        )
                        if (idx < SettingsPage.entries.lastIndex) {
                            FocusDivider(horizontalPadding = FocusSpacing.lg)
                        }
                    }
                }

                SectionHeader(
                    title = if (strings.isBangla) "শেয়ার ও কমিউনিটি" else "SHARE & COMMUNITY",
                )
                FocusCard(padding = 0.dp) {
                    if (onShareProgress != null) {
                        FocusListRow(
                            title = if (strings.isBangla) "প্রগ্রেস কার্ড শেয়ার করুন" else "Share progress card",
                            subtitle = if (strings.isBangla) "আজ, 7 দিন, 30 দিন বা সর্বমোট ফটো কার্ড" else "Today, 7d, 30d or all-time photo card",
                            icon = AppIcons.Share,
                            onClick = onShareProgress,
                            trailing = {
                                Icon(
                                    imageVector = AppIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = FocusTheme.palette.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        FocusDivider(horizontalPadding = FocusSpacing.lg)
                    }
                    if (onShareAppCard != null) {
                        FocusListRow(
                            title = if (strings.isBangla) "FocusLock শেয়ার করুন" else "Share FocusLock",
                            subtitle = if (strings.isBangla) "বন্ধুদের পাঠানোর জন্য অ্যাপ কার্ড" else "Branded invite card for friends",
                            icon = AppIcons.Leaf,
                            onClick = onShareAppCard,
                            trailing = {
                                Icon(
                                    imageVector = AppIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = FocusTheme.palette.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        FocusDivider(horizontalPadding = FocusSpacing.lg)
                    }
                    FocusListRow(
                        title = if (strings.isBangla) "Facebook গ্রুপ" else "Facebook Group",
                        subtitle = if (strings.isBangla) "কার্ড শেয়ার, প্রশ্ন ও ফিডব্যাক" else "Share cards, tips & feedback",
                        icon = AppIcons.Community,
                        onClick = { CommunityLinks.openUrl(context, CommunityLinks.FACEBOOK_GROUP) },
                        trailing = {
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = FocusTheme.palette.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                    FocusDivider(horizontalPadding = FocusSpacing.lg)
                    FocusListRow(
                        title = if (strings.isBangla) "Telegram চ্যানেল" else "Telegram Channel",
                        subtitle = "@FocusLock786",
                        icon = AppIcons.Bell,
                        onClick = { CommunityLinks.openUrl(context, CommunityLinks.TELEGRAM_CHANNEL) },
                        trailing = {
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = FocusTheme.palette.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }

                Spacer(Modifier.height(FocusSpacing.xs))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "FocusLock • v$appVersion",
                        style = MaterialTheme.typography.labelSmall,
                        color = FocusTheme.palette.textMuted,
                    )
                }
                Spacer(Modifier.height(FocusSpacing.xs))
            }
        }
    }

    if (showRestoreDialog) {
        RestoreBackupDialog(
            input = restoreInput,
            onInputChange = { restoreInput = it },
            onConfirm = {
                val result = onImportBackupJson(restoreInput.trim())
                backupStatus = result.fold(
                    onSuccess = { it to true },
                    onFailure = { (it.message ?: st.invalidBackupJson) to false },
                )
                showRestoreDialog = false
            },
            onDismiss = { showRestoreDialog = false },
        )
    }

    if (showOemDialog) {
        OemGuidanceDialog(
            guidance = oemGuidance,
            onOpenBattery = {
                showOemDialog = false
                PermissionManager.openBatteryOptimizationSettings(context)
            },
            onOpenAppInfo = {
                showOemDialog = false
                PermissionManager.openAppInfoSettings(context)
            },
            onDismiss = { showOemDialog = false },
        )
    }

    if (showResetConfirm) {
        DeleteDataConfirmDialog(
            onConfirm = {
                showResetConfirm = false
                if (!lockState.isDestructiveDataLocked) {
                    onDeleteAllData()
                }
            },
            onDismiss = { showResetConfirm = false },
        )
    }
}

private fun SettingsPage.localizedTitle(st: SettingsStrings): String = when (this) {
    SettingsPage.PROTECTION -> st.pageProtection
    SettingsPage.STRICT_MODE -> st.pageStrictMode
    SettingsPage.FOCUS -> st.pageFocus
    SettingsPage.ROUTINES -> st.pageRoutines
    SettingsPage.APPEARANCE -> st.pageAppearance
    SettingsPage.PRIVACY_DATA -> st.pagePrivacyData
    SettingsPage.ABOUT -> st.pageAbout
}
