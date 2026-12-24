package com.shawon.focuslock.core.permissions

import android.os.Build

data class OemGuidance(
    val manufacturerName: String,
    val title: String,
    val steps: List<String>,
)

object OemGuidanceProvider {

    fun getGuidance(manufacturer: String = Build.MANUFACTURER.orEmpty()): OemGuidance {
        val lower = manufacturer.lowercase()
        return when {
            lower.contains("xiaomi") || lower.contains("redmi") || lower.contains("poco") -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Xiaomi / Redmi / Poco" },
                title = "MIUI / HyperOS background reliability",
                steps = listOf(
                    "Open App Info > Battery saver and select No restrictions.",
                    "If available, enable Autostart for FocusLock.",
                    "Lock FocusLock in the Recents screen if sessions stop early.",
                    "If Accessibility shows as restricted, open App Info > More > Allow restricted settings.",
                ),
            )
            lower.contains("samsung") -> OemGuidance(
                manufacturerName = "Samsung",
                title = "One UI background reliability",
                steps = listOf(
                    "Open App Info > Battery and choose Unrestricted.",
                    "In Device Care > Battery > Background usage limits, add FocusLock to Never sleeping apps.",
                    "Confirm Accessibility remains enabled after system updates.",
                ),
            )
            lower.contains("vivo") || lower.contains("iqoo") -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Vivo" },
                title = "Funtouch / OriginOS reliability",
                steps = listOf(
                    "Open App Info > Battery and allow high background power usage.",
                    "Allow Autostart if shown in your phone's Security/Manager app.",
                    "Re-check Accessibility permission after restarting your phone.",
                ),
            )
            lower.contains("oppo") || lower.contains("realme") || lower.contains("oneplus") -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Oppo / Realme / OnePlus" },
                title = "ColorOS / Realme UI reliability",
                steps = listOf(
                    "Open App Info > Battery usage and enable Allow background activity.",
                    "Enable Auto-launch if available in your device settings.",
                    "For Android 13+ sideloaded apps, allow restricted settings in App Info to toggle Accessibility.",
                ),
            )
            lower.contains("huawei") || lower.contains("honor") -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Huawei / Honor" },
                title = "EMUI / MagicOS reliability",
                steps = listOf(
                    "Open App Info > Battery > App launch and switch to Manage manually.",
                    "Keep Auto-launch and Run in background enabled.",
                    "Re-verify Accessibility status if the system clears background services.",
                ),
            )
            else -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Android" },
                title = "Keep FocusLock reliable in the background",
                steps = listOf(
                    "Set Battery usage to Unrestricted in App Info if sessions stop when the screen is off.",
                    "Keep Accessibility and Notifications enabled for timely protection updates.",
                    "For Android 13+ installs outside Google Play, open App Info menu > Allow restricted settings if Accessibility is grayed out.",
                ),
            )
        }
    }
}
