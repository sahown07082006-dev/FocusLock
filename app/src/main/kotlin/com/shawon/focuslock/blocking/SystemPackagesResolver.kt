package com.shawon.focuslock.blocking

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class SystemPackagesResolver(private val context: Context) {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshing = AtomicBoolean(false)

    @Volatile
    private var cachedLauncherPackages: Set<String> = DEFAULT_LAUNCHER_PACKAGES

    @Volatile
    private var cachedEmergencyPackages: Set<String> = DEFAULT_EMERGENCY_PACKAGES

    @Volatile
    private var cachedSystemExemptPackages: Set<String> = DEFAULT_SYSTEM_EXEMPT

    @Volatile
    private var lastRefreshMs: Long = 0L

    fun launcherPackages(): Set<String> {
        triggerRefreshIfStale()
        return cachedLauncherPackages
    }

    fun emergencyPackages(): Set<String> {
        triggerRefreshIfStale()
        return cachedEmergencyPackages
    }

    fun systemExemptPackages(): Set<String> {
        triggerRefreshIfStale()
        return cachedSystemExemptPackages
    }

    fun refreshAsync() {
        if (!refreshing.compareAndSet(false, true)) return
        ioScope.launch {
            try {
                refresh()
            } finally {
                refreshing.set(false)
            }
        }
    }

    fun refresh() {
        val pm = context.packageManager

        val rawLaunchers = buildSet {
            addAll(DEFAULT_LAUNCHER_PACKAGES)
            try {
                val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
                pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo?.packageName?.let { add(it) }
                pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    .mapNotNullTo(this) { it.activityInfo?.packageName }
                pm.queryIntentActivities(homeIntent, PackageManager.MATCH_ALL)
                    .mapNotNullTo(this) { it.activityInfo?.packageName }
            } catch (_: Exception) {
                // Safe ignore
            }
        }
        val launchers = rawLaunchers - BlockDecisionEngine.SETTINGS_PACKAGES

        val emergency = buildSet {
            addAll(DEFAULT_EMERGENCY_PACKAGES)
            try {
                val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                telecom?.defaultDialerPackage?.let { if (it.isNotBlank()) add(it) }
            } catch (_: Exception) {
                // Safe ignore
            }
        }

        val systemExempt = buildSet {
            addAll(DEFAULT_SYSTEM_EXEMPT)
            try {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.enabledInputMethodList?.mapNotNullTo(this) { it.packageName }
            } catch (_: Exception) {
                // Safe ignore
            }
            try {
                val calcIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
                pm.queryIntentActivities(calcIntent, 0)
                    .mapNotNullTo(this) { it.activityInfo?.packageName }
            } catch (_: Exception) {
                // Safe ignore
            }
            try {
                val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
                pm.queryIntentActivities(alarmIntent, 0)
                    .mapNotNullTo(this) { it.activityInfo?.packageName }
            } catch (_: Exception) {
                // Safe ignore
            }
        }

        cachedLauncherPackages = launchers
        cachedEmergencyPackages = emergency
        cachedSystemExemptPackages = systemExempt
        lastRefreshMs = System.currentTimeMillis()
    }

    private fun triggerRefreshIfStale() {
        val now = System.currentTimeMillis()
        if (lastRefreshMs == 0L || now - lastRefreshMs > CACHE_TTL_MS) {
            refreshAsync()
        }
    }

    companion object {
        private const val CACHE_TTL_MS = 30 * 60 * 1000L

        private val DEFAULT_LAUNCHER_PACKAGES = setOf(
            "com.google.android.apps.nexuslauncher",
            "com.android.launcher",
            "com.android.launcher3",
            "com.sec.android.app.launcher",
            "com.miui.home",
            "com.mi.android.globallauncher",
            "com.oppo.launcher",
            "com.oplus.launcher",
            "com.bbk.launcher2",
            "com.vivo.launcher",
            "com.transsion.hilauncher",
            "com.transsion.XOSLauncher",
            "com.itel.launcher",
            "com.huawei.android.launcher",
            "com.hihonor.android.launcher",
            "com.nothing.launcher",
            "com.motorola.launcher3",
            "com.teslacoilsw.launcher",
            "app.lawnchair",
            "bitpit.launcher",
        )

        private val DEFAULT_EMERGENCY_PACKAGES = setOf(
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.incallui",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.samsung.android.incallui",
            "com.android.emergency",
            "com.google.android.apps.safetyhub",
        )

        private val DEFAULT_SYSTEM_EXEMPT = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.vpndialogs",
            "com.android.documentsui",
            "com.google.android.documentsui",
            "com.google.android.gms",
            "com.samsung.android.settings.intelligence",
            "com.android.deskclock",
            "com.google.android.deskclock",
            "com.sec.android.app.clockpackage",
            "com.coloros.alarmclock",
            "com.oneplus.deskclock",
            "com.android.calculator2",
            "com.google.android.calculator",
            "com.sec.android.app.popupcalculator",
            "com.miui.calculator",
            "com.coloros.calculator",
            "com.oneplus.calculator",
            "com.miui.compass",
            "com.samsung.android.app.compass",
            "com.huawei.compass",
            "com.oplus.compass",
            "com.coloros.compass2",
        )
    }
}
