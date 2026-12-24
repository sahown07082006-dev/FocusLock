package com.shawon.focuslock.core.permissions

import android.os.Build

data class OemGuidance(
    val manufacturerName: String,
    val title: String,
    val steps: List<String>,
)

object OemGuidanceProvider {

    fun getGuidance(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        isBangla: Boolean = false,
    ): OemGuidance {
        val lower = manufacturer.lowercase()
        if (isBangla) return getBanglaGuidance(manufacturer, lower)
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

    private fun getBanglaGuidance(manufacturer: String, lower: String): OemGuidance = when {
        lower.contains("xiaomi") || lower.contains("redmi") || lower.contains("poco") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Xiaomi / Redmi / Poco" },
            title = "MIUI / HyperOS ব্যাকগ্রাউন্ড নির্ভরযোগ্যতা",
            steps = listOf(
                "App Info > Battery saver-এ গিয়ে No restrictions নির্বাচন করুন।",
                "সুযোগ থাকলে FocusLock-এর জন্য Autostart চালু করুন।",
                "সেশন মাঝপথে বন্ধ হলে Recents স্ক্রিনে FocusLock লক করে রাখুন।",
                "Accessibility সীমাবদ্ধ দেখালে App Info > More > Allow restricted settings চালু করুন।",
            ),
        )
        lower.contains("samsung") -> OemGuidance(
            manufacturerName = "Samsung",
            title = "One UI ব্যাকগ্রাউন্ড নির্ভরযোগ্যতা",
            steps = listOf(
                "App Info > Battery-তে গিয়ে Unrestricted বেছে নিন।",
                "Device Care > Battery > Background usage limits-এ Never sleeping apps-এ FocusLock যোগ করুন।",
                "সিস্টেম আপডেটের পর Accessibility চালু আছে কি না নিশ্চিত করুন।",
            ),
        )
        lower.contains("vivo") || lower.contains("iqoo") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Vivo" },
            title = "Funtouch / OriginOS নির্ভরযোগ্যতা",
            steps = listOf(
                "App Info > Battery-তে গিয়ে high background power usage অনুমতি দিন।",
                "ফোনের Security/iManager অ্যাপে থাকলে Autostart চালু করুন।",
                "ফোন রিস্টার্টের পর Accessibility অনুমতি আবার যাচাই করুন।",
            ),
        )
        lower.contains("oppo") || lower.contains("realme") || lower.contains("oneplus") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Oppo / Realme / OnePlus" },
            title = "ColorOS / Realme UI নির্ভরযোগ্যতা",
            steps = listOf(
                "App Info > Battery usage-এ Allow background activity চালু করুন।",
                "ডিভাইস সেটিংসে থাকলে Auto-launch চালু রাখুন।",
                "Android 13+ সাইডলোড অ্যাপে Accessibility অন করতে App Info থেকে Allow restricted settings চালু করুন।",
            ),
        )
        lower.contains("huawei") || lower.contains("honor") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Huawei / Honor" },
            title = "EMUI / MagicOS নির্ভরযোগ্যতা",
            steps = listOf(
                "App Info > Battery > App launch-এ Manage manually চালু করুন।",
                "Auto-launch এবং Run in background চালু রাখুন।",
                "সিস্টেম ব্যাকগ্রাউন্ড সার্ভিস বন্ধ করলে Accessibility স্ট্যাটাস পুনরায় যাচাই করুন।",
            ),
        )
        else -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Android" },
            title = "ব্যাকগ্রাউন্ডে FocusLock সচল রাখুন",
            steps = listOf(
                "স্ক্রিন বন্ধ হলে সেশন থেমে গেলে App Info-তে Battery usage Unrestricted করুন।",
                "সময়মতো সুরক্ষা আপডেটের জন্য Accessibility ও Notifications চালু রাখুন।",
                "Android 13+-এ সাইডলোড করলে Accessibility অন করতে App Info মেনু > Allow restricted settings চালু করুন।",
            ),
        )
    }
}
