package com.shawon.focuslock.features.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.update.AppUpdater
import com.shawon.focuslock.core.update.ReleaseUpdateInfo
import com.shawon.focuslock.core.update.UpdateCheckResult
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private sealed interface UpdateDialogState {
    data object Checking : UpdateDialogState
    data class UpToDate(val version: String) : UpdateDialogState
    data class Available(val info: ReleaseUpdateInfo) : UpdateDialogState
    data class Downloading(val info: ReleaseUpdateInfo, val downloaded: Long, val total: Long) : UpdateDialogState
    data class ReadyToInstall(val apkFile: File) : UpdateDialogState
    data class Failed(val message: String) : UpdateDialogState
}

@Composable
fun InAppUpdateDialog(
    releasesFallbackUrl: String,
    preloadedInfo: ReleaseUpdateInfo? = null,
    resumeRefreshTick: Int = 0,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = FocusTheme.strings.isBangla
    val c = FocusTheme.strings.common

    var state by remember(preloadedInfo) { mutableStateOf<UpdateDialogState>(if (preloadedInfo != null) UpdateDialogState.Available(preloadedInfo) else UpdateDialogState.Checking) }
    var retryTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(retryTick, preloadedInfo) {
        if (retryTick == 0L && preloadedInfo != null) return@LaunchedEffect
        state = UpdateDialogState.Checking
        state = when (val res = AppUpdater.checkLatestRelease(context)) {
            is UpdateCheckResult.Available -> UpdateDialogState.Available(res.info)
            is UpdateCheckResult.UpToDate -> UpdateDialogState.UpToDate(res.currentVersion)
            is UpdateCheckResult.Error -> UpdateDialogState.Failed(res.message)
        }
    }

    fun startDownloadAndInstall(info: ReleaseUpdateInfo) {
        scope.launch {
            state = UpdateDialogState.Downloading(info, 0L, info.apkSizeBytes)
            val result = AppUpdater.downloadApk(context, info.apkDownloadUrl) { dl, tot ->
                state = UpdateDialogState.Downloading(info, dl, if (tot > 0L) tot else info.apkSizeBytes)
            }
            result.fold(
                onSuccess = { file ->
                    if (AppUpdater.canInstallPackages(context)) {
                        val launched = AppUpdater.launchApkInstaller(context, file)
                        if (launched) onDismiss() else state = UpdateDialogState.ReadyToInstall(file)
                    } else {
                        state = UpdateDialogState.ReadyToInstall(file)
                    }
                },
                onFailure = { err ->
                    state = UpdateDialogState.Failed(err.message ?: "Download failed")
                },
            )
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (state !is UpdateDialogState.Downloading) onDismiss()
        },
        shape = RoundedCornerShape(FocusRadius.modal),
        containerColor = FocusTheme.palette.surface,
        title = {
            val title = when (state) {
                is UpdateDialogState.Checking -> if (isBn) "আপডেট যাচাই" else "Checking updates"
                is UpdateDialogState.UpToDate -> if (isBn) "আপ-টু-ডেট" else "Up to date"
                is UpdateDialogState.Available -> if (isBn) "নতুন আপডেট পাওয়া গেছে" else "Update available"
                is UpdateDialogState.Downloading -> if (isBn) "ডাউনলোড হচ্ছে..." else "Downloading..."
                is UpdateDialogState.ReadyToInstall -> if (isBn) "ইনস্টলের অনুমতি দিন" else "Ready to install"
                is UpdateDialogState.Failed -> if (isBn) "যাচাই করা যায়নি" else "Check failed"
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = FocusTheme.palette.textPrimary)
        },
        text = {
            when (val st = state) {
                is UpdateDialogState.Checking -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = FocusTheme.palette.accent)
                        Text(
                            text = if (isBn) "সর্বশেষ রিলিজ পরীক্ষা করা হচ্ছে..." else "Checking latest release...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }
                is UpdateDialogState.UpToDate -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(AppIcons.Check, contentDescription = null, tint = FocusTheme.palette.success, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isBn) "FocusLock v${st.version} হলো সর্বশেষ সংস্করণ।" else "FocusLock v${st.version} is the latest version.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }
                is UpdateDialogState.Available -> {
                    val sizeMb = if (st.info.apkSizeBytes > 0L) {
                        String.format(Locale.US, "%.1f MB", st.info.apkSizeBytes / (1024f * 1024f))
                    } else ""
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "v${st.info.currentVersion} → v${st.info.latestVersion}" + if (sizeMb.isNotEmpty()) " • $sizeMb" else "",
                            style = MaterialTheme.typography.titleMedium,
                            color = FocusTheme.palette.accent,
                        )
                        if (st.info.releaseNotes.isNotBlank()) {
                            Text(st.info.releaseNotes, style = MaterialTheme.typography.bodyMedium, color = FocusTheme.palette.textSecondary)
                        }
                    }
                }
                is UpdateDialogState.Downloading -> {
                    val frac = if (st.total > 0L) (st.downloaded.toFloat() / st.total.toFloat()).coerceIn(0f, 1f) else 0f
                    val pct = (frac * 100f).toInt()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (st.total > 0L) {
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(FocusRadius.pill)),
                                color = FocusTheme.palette.accent,
                                trackColor = FocusTheme.palette.surfaceElevated,
                            )
                            Text(
                                text = String.format(Locale.US, "%d%% • %.1f / %.1f MB", pct, st.downloaded / (1024f * 1024f), st.total / (1024f * 1024f)),
                                style = MaterialTheme.typography.labelMedium,
                                color = FocusTheme.palette.textSecondary,
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(FocusRadius.pill)), color = FocusTheme.palette.accent)
                        }
                    }
                }
                is UpdateDialogState.ReadyToInstall -> {
                    Text(
                        text = if (isBn) "অ্যাপ আপডেট করতে সেটিংস থেকে FocusLock-কে ইনস্টলের অনুমতি দিন, তারপর ইনস্টল চাপুন।" else "Allow FocusLock to install updates in Settings, then tap Install.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                }
                is UpdateDialogState.Failed -> {
                    Text(
                        text = if (isBn) "আপডেট যাচাই করা যায়নি (${st.message})। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।" else "Could not check updates (${st.message}). Check your connection and try again.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                }
            }
        },
        confirmButton = {
            when (val st = state) {
                is UpdateDialogState.Available -> TextButton(onClick = { startDownloadAndInstall(st.info) }) {
                    Text(if (isBn) "আপডেট করুন" else "Update now", color = FocusTheme.palette.accent)
                }
                is UpdateDialogState.ReadyToInstall -> {
                    val canInstall = remember(resumeRefreshTick, state) { AppUpdater.canInstallPackages(context) }
                    Row {
                        if (!canInstall) {
                            TextButton(onClick = { AppUpdater.openInstallUnknownAppsSettings(context) }) {
                                Text(if (isBn) "সেটিংস" else "Settings", color = FocusTheme.palette.accent)
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        TextButton(onClick = {
                            if (canInstall) {
                                if (AppUpdater.launchApkInstaller(context, st.apkFile)) onDismiss()
                            } else {
                                AppUpdater.openInstallUnknownAppsSettings(context)
                            }
                        }) {
                            Text(if (isBn) "ইনস্টল" else "Install", color = FocusTheme.palette.accent)
                        }
                    }
                }
                is UpdateDialogState.Failed -> TextButton(onClick = { retryTick += 1L }) {
                    Text(if (isBn) "আবার চেষ্টা" else "Retry", color = FocusTheme.palette.accent)
                }
                is UpdateDialogState.UpToDate -> TextButton(onClick = onDismiss) {
                    Text(c.close, color = FocusTheme.palette.accent)
                }
                else -> Unit
            }
        },
        dismissButton = {
            when (state) {
                is UpdateDialogState.Failed -> TextButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(releasesFallbackUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    onDismiss()
                }) {
                    Text(if (isBn) "ব্রাউজার" else "Browser", color = FocusTheme.palette.textSecondary)
                }
                is UpdateDialogState.Available, is UpdateDialogState.Checking, is UpdateDialogState.ReadyToInstall -> {
                    TextButton(onClick = onDismiss) { Text(c.cancel, color = FocusTheme.palette.textSecondary) }
                }
                else -> Unit
            }
        },
    )
}
