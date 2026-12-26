package com.shawon.focuslock.core.permissions

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import com.shawon.focuslock.MainActivity
import com.shawon.focuslock.blocking.FocusAccessibilityService

object PermissionManager {

    private enum class PendingReturnTarget {
        NONE,
        ACCESSIBILITY,
        OVERLAY,
    }

    private const val PENDING_RETURN_TTL_MS = 120_000L
    private const val OVERLAY_POLL_MS = 350L
    private const val OVERLAY_MAX_POLL_MS = 90_000L

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var pendingTarget: PendingReturnTarget = PendingReturnTarget.NONE

    @Volatile
    private var pendingArmedAtMs: Long = 0L

    @Volatile
    private var overlayAppContext: Context? = null

    private val overlayPollRunnable = object : Runnable {
        override fun run() {
            val ctx = overlayAppContext ?: return
            val elapsed = System.currentTimeMillis() - pendingArmedAtMs
            if (pendingTarget != PendingReturnTarget.OVERLAY || elapsed > OVERLAY_MAX_POLL_MS) {
                cancelPendingAutoReturn()
                return
            }
            if (isOverlayGranted(ctx)) {
                cancelPendingAutoReturn()
                bringAppToFront(ctx)
                return
            }
            mainHandler.postDelayed(this, OVERLAY_POLL_MS)
        }
    }

    fun isAccessibilityEnabledInSettings(context: Context): Boolean {
        return try {
            val enabledFlag = Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                0,
            )
            if (enabledFlag != 1) return false

            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false

            val expected = ComponentName(context, FocusAccessibilityService::class.java)
            val expectedFlat = expected.flattenToString()
            val expectedShort = expected.flattenToShortString()

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val item = splitter.next()
                if (item.equals(expectedFlat, ignoreCase = true) ||
                    item.equals(expectedShort, ignoreCase = true)
                ) {
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun isAccessibilityServiceActiveInManager(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
            val expected = ComponentName(context, FocusAccessibilityService::class.java)
            val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            enabled.any { info ->
                val rawId = info.id ?: return@any false
                val parsed = ComponentName.unflattenFromString(rawId)
                parsed == expected ||
                    rawId.equals(expected.flattenToString(), ignoreCase = true) ||
                    rawId.equals(expected.flattenToShortString(), ignoreCase = true)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun isOverlayGranted(context: Context): Boolean {
        return try {
            Settings.canDrawOverlays(context)
        } catch (_: Exception) {
            false
        }
    }

    fun isUsageAccessGranted(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
            if (mode == AppOpsManager.MODE_DEFAULT) {
                context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                mode == AppOpsManager.MODE_ALLOWED
            }
        } catch (_: Exception) {
            false
        }
    }

    fun isNotificationGranted(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (!manager.areNotificationsEnabled()) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isExactAlarmGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                alarmManager?.canScheduleExactAlarms() ?: false
            } catch (_: Exception) {
                false
            }
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun openAccessibilitySettings(context: Context) {
        armPendingReturn(PendingReturnTarget.ACCESSIBILITY, context)
        launchSafe(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openOverlaySettings(context: Context) {
        if (!isOverlayGranted(context)) {
            armPendingReturn(PendingReturnTarget.OVERLAY, context)
            mainHandler.postDelayed(overlayPollRunnable, OVERLAY_POLL_MS)
        }
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        launchSafe(context, intent)
    }

    fun openUsageAccessSettings(context: Context) {
        val direct = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        if (!tryStart(context, direct)) {
            launchSafe(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        launchSafe(context, intent)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}"),
            )
            launchSafe(context, intent)
        } else {
            openAppInfoSettings(context)
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        if (!isIgnoringBatteryOptimizations(context)) {
            val direct = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            )
            if (tryStart(context, direct)) return
        }
        if (!tryStart(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) {
            openAppInfoSettings(context)
        }
    }

    fun isRestrictiveOem(): Boolean {
        val m = Build.MANUFACTURER.orEmpty().lowercase()
        return listOf(
            "xiaomi", "redmi", "poco",
            "oppo", "realme", "oneplus",
            "vivo", "iqoo",
            "infinix", "tecno", "itel", "transsion",
            "huawei", "honor", "asus", "meizu",
        ).any { m.contains(it) }
    }

    fun openOemAutostartSettings(context: Context): Boolean {
        val candidates = listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ComponentName("com.miui.securitycenter", "com.miui.appmanager.ApplicationsDetailsActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentName("com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity"),
            ComponentName("com.letv.android.letvsafe", "com.letv.android.letvsafe.AutobootManageActivity"),
        )
        for (component in candidates) {
            val intent = Intent().apply { this.component = component }
            if (tryStart(context, intent)) return true
        }
        openAppInfoSettings(context)
        return false
    }

    fun openSecuritySettings(context: Context) {
        if (!tryStart(context, Intent(Settings.ACTION_SECURITY_SETTINGS))) {
            launchSafe(context, Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun openAppInfoSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
        tryStart(context, intent)
    }

    fun onAccessibilityConnected(context: Context) {
        val age = System.currentTimeMillis() - pendingArmedAtMs
        if (pendingTarget == PendingReturnTarget.ACCESSIBILITY && age in 0..PENDING_RETURN_TTL_MS) {
            cancelPendingAutoReturn()
            mainHandler.post { bringAppToFront(context.applicationContext) }
        }
    }

    fun cancelPendingAutoReturn() {
        pendingTarget = PendingReturnTarget.NONE
        pendingArmedAtMs = 0L
        overlayAppContext = null
        mainHandler.removeCallbacks(overlayPollRunnable)
    }

    private fun armPendingReturn(target: PendingReturnTarget, context: Context) {
        mainHandler.removeCallbacks(overlayPollRunnable)
        pendingTarget = target
        pendingArmedAtMs = System.currentTimeMillis()
        overlayAppContext = context.applicationContext
    }

    private fun bringAppToFront(context: Context) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Safe ignore if OEM blocks background start
        }
    }

    private fun launchSafe(context: Context, intent: Intent) {
        if (!tryStart(context, intent)) openAppInfoSettings(context)
    }

    private fun tryStart(context: Context, intent: Intent): Boolean {
        return try {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
