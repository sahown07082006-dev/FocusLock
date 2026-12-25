package com.shawon.focuslock.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
)

sealed class UpdateCheckResult {
    data class Available(val info: ReleaseUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdater {

    private const val REPO_PATH = "sahown07082006-dev/FocusLock"
    private const val LATEST_API = "https://api.github.com/repos/$REPO_PATH/releases/latest"
    private const val LATEST_WEB = "https://github.com/$REPO_PATH/releases/latest"
    private const val USER_AGENT = "Mozilla/5.0 (Android) FocusLock-Updater"

    fun currentVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    suspend fun checkLatestRelease(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val current = currentVersionName(context)
        try {
            val conn = (URL(LATEST_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = conn.responseCode
            if (code == 403 || code == 429) {
                conn.disconnect()
                return@withContext checkViaWebRedirect(current)
            }
            if (code == 404) {
                conn.disconnect()
                return@withContext checkViaWebRedirect(current)
            }
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
            val notes = json.optString("body").trim()
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }
            if (tag.isNotBlank() && apkUrl.isNotBlank() && isNewerVersion(tag, current)) {
                UpdateCheckResult.Available(ReleaseUpdateInfo(tag, current, notes, apkUrl, apkSize))
            } else {
                UpdateCheckResult.UpToDate(current)
            }
        } catch (_: Exception) {
            checkViaWebRedirect(current)
        }
    }

    private fun checkViaWebRedirect(current: String): UpdateCheckResult {
        return try {
            val conn = (URL(LATEST_WEB).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = conn.responseCode
            val location = conn.getHeaderField("Location").orEmpty()
            conn.disconnect()

            if (code == 404 || location.contains("/login")) {
                return UpdateCheckResult.Error("Repo private or not found (HTTP $code)")
            }
            if (code !in 300..399 && code !in 200..299) {
                return UpdateCheckResult.Error("HTTP $code")
            }
            if (!location.contains("/releases/tag/")) {
                return UpdateCheckResult.UpToDate(current)
            }

            val rawTag = location.substringAfterLast("/releases/tag/").substringBefore("?").trim()
            val cleanTag = rawTag.removePrefix("v").removePrefix("V")
            if (cleanTag.isBlank() || !isNewerVersion(cleanTag, current)) {
                return UpdateCheckResult.UpToDate(current)
            }

            val assetsUrl = "https://github.com/$REPO_PATH/releases/expanded_assets/$rawTag"
            val assetConn = (URL(assetsUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val html = if (assetConn.responseCode in 200..299) {
                assetConn.inputStream.bufferedReader().use { it.readText() }
            } else {
                ""
            }
            assetConn.disconnect()

            val match = Regex("""href=["']([^"']+\.apk)["']""", RegexOption.IGNORE_CASE).find(html)
            val href = match?.groupValues?.getOrNull(1).orEmpty()
            val apkUrl = when {
                href.startsWith("http") -> href
                href.isNotBlank() -> "https://github.com$href"
                else -> "https://github.com/$REPO_PATH/releases/download/$rawTag/app-release.apk"
            }

            UpdateCheckResult.Available(
                ReleaseUpdateInfo(
                    latestVersion = cleanTag,
                    currentVersion = current,
                    releaseNotes = "",
                    apkDownloadUrl = apkUrl,
                    apkSizeBytes = 0L,
                ),
            )
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val tempFile = File(dir, "focuslock-update.apk.tmp")
            val outFile = File(dir, "focuslock-update.apk")

            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("HTTP $code"))
                }
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    tempFile.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastNotify = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastNotify > 120L || (total > 0 && downloaded >= total)) {
                                lastNotify = now
                                withContext(Dispatchers.Main) { onProgress(downloaded, total) }
                            }
                        }
                    }
                }
                if (tempFile.length() <= 0L) {
                    tempFile.delete()
                    return@withContext Result.failure(IllegalStateException("Empty download"))
                }
                if (!tempFile.renameTo(outFile)) {
                    tempFile.copyTo(outFile, overwrite = true)
                    tempFile.delete()
                }
                Result.success(outFile)
            } catch (e: Exception) {
                tempFile.delete()
                throw e
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun isNewerVersion(candidate: String, current: String): Boolean {
        val cParts = candidate.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val curParts = current.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val a = cParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a > b) return true
            if (a < b) return false
        }
        return false
    }
}
