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
                title = "MIUI / HyperOS reliability & sideload guide",
                steps = listOf(
                    "Restricted settings (Android 13+): first try turning Accessibility ON once to trigger the popup, then open App Info (⋮ menu or bottom) > Allow restricted settings, and return to enable it.",
                    "Open App Info > Other permissions and enable Display pop-up windows while running in the background (needed for instant block screen).",
                    "Open App Info > Battery saver and select No restrictions, and enable Autostart if available.",
                    "Turn off 'Pause app activity if unused' in App Info, and lock FocusLock in Recents if sessions stop early.",
                ),
            )
            lower.contains("samsung") -> OemGuidance(
                manufacturerName = "Samsung",
                title = "One UI reliability & sideload guide",
                steps = listOf(
                    "Restricted settings (Android 13+): first try turning Accessibility ON once, then open App Info > ⋮ > Allow restricted settings, and turn Accessibility ON.",
                    "One UI 6+: if installs or updates are blocked, temporarily toggle off Auto Blocker in Settings > Security and privacy.",
                    "Open App Info > Battery and choose Unrestricted, and add FocusLock to Never sleeping apps in Device Care.",
                    "Turn off 'Pause app activity if unused' in App Info so scheduled routines stay active.",
                ),
            )
            lower.contains("infinix") || lower.contains("tecno") || lower.contains("itel") || lower.contains("transsion") -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Infinix / Tecno / Itel" },
                title = "HiOS / XOS reliability & sideload guide",
                steps = listOf(
                    "Restricted settings (Android 13+): first try turning Accessibility ON once to trigger the popup, then open App Info > ⋮ > Allow restricted settings.",
                    "Open Phone Master > App Management / Auto-start management and allow FocusLock to auto-start.",
                    "In App Info > Battery / Power Marathon, set FocusLock to Unrestricted (disable app freeze/optimization).",
                    "Turn off 'Pause app activity if unused' and lock FocusLock in Recents so services aren't killed.",
                ),
            )
            lower.contains("vivo") || lower.contains("iqoo") -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Vivo / iQOO" },
                title = "Funtouch / OriginOS reliability & sideload guide",
                steps = listOf(
                    "Restricted settings (Android 13+): first try turning Accessibility ON once, then open App Info > ⋮ > Allow restricted settings.",
                    "Enable Display pop-up window / Background pop-up in App Info > Permissions so the block screen opens reliably.",
                    "Open App Info > Battery and allow high background power usage, plus Autostart in iManager if available.",
                    "Turn off 'Pause app activity if unused' and re-check Accessibility after restarting your phone.",
                ),
            )
            lower.contains("oppo") || lower.contains("realme") || lower.contains("oneplus") -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Oppo / Realme / OnePlus" },
                title = "ColorOS / Realme UI reliability & sideload guide",
                steps = listOf(
                    "Restricted settings (Android 13+): first try turning Accessibility ON once, then open App Info > ⋮ > Allow restricted settings.",
                    "Open App Info > Battery usage and enable Allow background activity (plus Auto-launch if shown).",
                    "Turn off 'Pause app activity if unused' in App Info so routines and locks stay uninterrupted.",
                ),
            )
            lower.contains("huawei") || lower.contains("honor") -> OemGuidance(
                manufacturerName = manufacturer.ifBlank { "Huawei / Honor" },
                title = "EMUI / MagicOS background reliability",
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
                    "Restricted settings (Android 13+): first try turning Accessibility ON once to trigger the popup, then open App Info > ⋮ > Allow restricted settings, and turn Accessibility ON.",
                    "Set Battery usage to Unrestricted and turn off 'Pause app activity if unused' in App Info.",
                    "Keep Accessibility and Notifications enabled for timely protection updates.",
                ),
            )
        }
    }

    private fun getBanglaGuidance(manufacturer: String, lower: String): OemGuidance = when {
        lower.contains("xiaomi") || lower.contains("redmi") || lower.contains("poco") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Xiaomi / Redmi / Poco" },
            title = "MIUI / HyperOS নির্ভরযোগ্যতা ও সাইডলোড গাইড",
            steps = listOf(
                "Restricted settings (Android 13+): আগে একবার Accessibility চালু করার চেষ্টা করে পপআপ আনুন, তারপর App Info (উপরের ⋮ বা নিচে) > Allow restricted settings চালু করে ফিরে গিয়ে অন করুন।",
                "App Info > Other permissions-এ 'Display pop-up windows while running in the background' চালু করুন (তাৎক্ষণিক ব্লক স্ক্রিনের জন্য জরুরি)।",
                "App Info > Battery saver-এ No restrictions দিন এবং থাকলে Autostart চালু করুন।",
                "App Info-তে 'Pause app activity if unused' বন্ধ রাখুন এবং Recents-এ FocusLock লক করে রাখুন।",
            ),
        )
        lower.contains("samsung") -> OemGuidance(
            manufacturerName = "Samsung",
            title = "One UI নির্ভরযোগ্যতা ও সাইডলোড গাইড",
            steps = listOf(
                "Restricted settings (Android 13+): আগে একবার Accessibility চালু করার চেষ্টা করুন, তারপর App Info > ⋮ > Allow restricted settings দিয়ে ফিরে গিয়ে অন করুন।",
                "One UI 6+: APK ইনস্টল/আপডেট আটকালে Settings > Security and privacy থেকে Auto Blocker সাময়িকভাবে বন্ধ করে চেষ্টা করুন।",
                "App Info > Battery-তে Unrestricted দিন এবং Device Care-এ Never sleeping apps-এ FocusLock যোগ করুন।",
                "App Info-তে 'Pause app activity if unused' বন্ধ রাখুন যাতে রুটিন বন্ধ না হয়।",
            ),
        )
        lower.contains("infinix") || lower.contains("tecno") || lower.contains("itel") || lower.contains("transsion") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Infinix / Tecno / Itel" },
            title = "HiOS / XOS নির্ভরযোগ্যতা ও সাইডলোড গাইড",
            steps = listOf(
                "Restricted settings (Android 13+): আগে একবার Accessibility চালু করার চেষ্টা করে পপআপ আনুন, তারপর App Info > ⋮ > Allow restricted settings চালু করুন।",
                "Phone Master > Auto-start management-এ গিয়ে FocusLock অনুমোদন দিন।",
                "App Info > Battery / Power Marathon-এ Unrestricted রাখুন (অ্যাপ ফ্রিজ বন্ধ করুন)।",
                "App Info-তে 'Pause app activity if unused' বন্ধ রাখুন এবং Recents-এ FocusLock লক করে রাখুন।",
            ),
        )
        lower.contains("vivo") || lower.contains("iqoo") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Vivo / iQOO" },
            title = "Funtouch / OriginOS নির্ভরযোগ্যতা ও সাইডলোড গাইড",
            steps = listOf(
                "Restricted settings (Android 13+): আগে একবার Accessibility চালু করার চেষ্টা করুন, তারপর App Info > ⋮ > Allow restricted settings চালু করুন।",
                "ব্লক স্ক্রিন ঠিকমতো দেখাতে App Info > Permissions-এ Background pop-up / Display pop-up window চালু করুন।",
                "App Info > Battery-তে high background power usage দিন এবং iManager-এ থাকলে Autostart চালু করুন।",
                "App Info-তে 'Pause app activity if unused' বন্ধ রাখুন এবং রিস্টার্টের পর Accessibility যাচাই করুন।",
            ),
        )
        lower.contains("oppo") || lower.contains("realme") || lower.contains("oneplus") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Oppo / Realme / OnePlus" },
            title = "ColorOS / Realme UI নির্ভরযোগ্যতা ও সাইডলোড গাইড",
            steps = listOf(
                "Restricted settings (Android 13+): আগে একবার Accessibility চালু করার চেষ্টা করুন, তারপর App Info > ⋮ > Allow restricted settings চালু করুন।",
                "App Info > Battery usage-এ Allow background activity চালু করুন (থাকলে Auto-launch-ও দিন)।",
                "App Info-তে 'Pause app activity if unused' বন্ধ রাখুন যাতে রুটিন ও লক সচল থাকে।",
            ),
        )
        lower.contains("huawei") || lower.contains("honor") -> OemGuidance(
            manufacturerName = manufacturer.ifBlank { "Huawei / Honor" },
            title = "EMUI / MagicOS ব্যাকগ্রাউন্ড নির্ভরযোগ্যতা",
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
                "Restricted settings (Android 13+): আগে একবার Accessibility চালু করার চেষ্টা করে পপআপ আনুন, তারপর App Info > ⋮ > Allow restricted settings চালু করে ফিরে গিয়ে অন করুন।",
                "App Info-তে Battery usage Unrestricted করুন এবং 'Pause app activity if unused' বন্ধ রাখুন।",
                "সময়মতো সুরক্ষা আপডেটের জন্য Accessibility ও Notifications চালু রাখুন।",
            ),
        )
    }
}
