package com.shawon.focuslock.data.cache

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class AppCategory(val label: String) {
    SOCIAL("Social"),
    VIDEO("Video"),
    GAMES("Games"),
    AUDIO("Audio"),
    PRODUCTIVITY("Productivity"),
    OTHER("Other"),
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val category: AppCategory,
)

class InstalledAppsRepository(private val context: Context) {

    private val loadMutex = Mutex()
    private val iconCache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    private val _apps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val apps: StateFlow<List<InstalledAppInfo>> = _apps.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    suspend fun loadApps(forceRefresh: Boolean = false): List<InstalledAppInfo> {
        return loadMutex.withLock {
            if (!forceRefresh && _apps.value.isNotEmpty()) {
                return@withLock _apps.value
            }
            _isLoading.value = true
            try {
                val scanned = withContext(Dispatchers.IO) { scanLaunchableApps() }
                _apps.value = scanned
                scanned
            } finally {
                _isLoading.value = false
            }
        }
    }

    suspend fun loadIcon(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val img = drawableToBitmap(drawable, ICON_SIZE_PX).asImageBitmap()
                iconCache.put(packageName, img)
                img
            } catch (_: Exception) {
                null
            }
        }
    }

    fun getCachedIcon(packageName: String): ImageBitmap? = iconCache.get(packageName)

    fun trimMemory() {
        iconCache.evictAll()
    }

    private fun scanLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = try {
            pm.queryIntentActivities(intent, 0)
        } catch (_: Exception) {
            emptyList()
        }

        val ownPkg = context.packageName
        val uniqueByPkg = LinkedHashMap<String, InstalledAppInfo>(resolved.size)

        for (info in resolved) {
            val appInfo = info.activityInfo?.applicationInfo ?: continue
            val pkg = appInfo.packageName ?: continue
            if (pkg == ownPkg || uniqueByPkg.containsKey(pkg)) continue

            val label = try {
                info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: appInfo.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: pkg
            } catch (_: Exception) {
                pkg
            }

            uniqueByPkg[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label,
                category = mapCategory(appInfo),
            )
        }

        return uniqueByPkg.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    private fun mapCategory(appInfo: ApplicationInfo): AppCategory = when (appInfo.category) {
        ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
        ApplicationInfo.CATEGORY_VIDEO -> AppCategory.VIDEO
        ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
        ApplicationInfo.CATEGORY_AUDIO -> AppCategory.AUDIO
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
        else -> AppCategory.OTHER
    }

    private fun drawableToBitmap(drawable: Drawable, targetPx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null &&
            drawable.bitmap.width <= targetPx * 2 && drawable.bitmap.height <= targetPx * 2
        ) {
            return drawable.bitmap
        }
        val bitmap = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetPx, targetPx)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        private const val ICON_SIZE_PX = 72
        private const val MAX_CACHE_BYTES = 6 * 1024 * 1024
    }
}
