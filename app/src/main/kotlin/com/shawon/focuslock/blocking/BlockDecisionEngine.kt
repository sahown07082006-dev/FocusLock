package com.shawon.focuslock.blocking

import com.shawon.focuslock.domain.model.BlockingMode

enum class BlockDecision {
    ALLOW,
    BLOCK,
    EXEMPT,
    UNKNOWN,
    PROTECTION_UNAVAILABLE,
}

data class BlockEvaluationInput(
    val sessionActive: Boolean,
    val foregroundPackage: String?,
    val ownPackageName: String,
    val allowedPackages: Set<String>,
    val launcherPackages: Set<String>,
    val emergencyPackages: Set<String>,
    val systemExemptPackages: Set<String>,
    val protectionAvailable: Boolean,
    val blockSettingsInStrictMode: Boolean = false,
    val blockingMode: BlockingMode = BlockingMode.ALLOWLIST,
)

object BlockDecisionEngine {

    val SETTINGS_PACKAGES = setOf(
        "com.android.settings",
        "com.google.android.settings.intelligence",
        "com.samsung.android.settings",
        "com.samsung.android.lool",
        "com.miui.securitycenter",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.iqoo.secure",
        "com.vivo.permissionmanager",
        "com.huawei.systemmanager",
        "com.hihonor.systemmanager",
        "com.oneplus.security",
        "com.oplus.appdetail",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.oplus.packageinstaller",
        "com.coloros.packageinstaller",
        "com.vivo.packageinstaller",
        "com.transsion.phonemaster",
    )

    fun evaluate(input: BlockEvaluationInput): BlockDecision {
        if (!input.sessionActive) return BlockDecision.ALLOW

        val pkg = input.foregroundPackage?.trim()
        if (pkg.isNullOrEmpty()) return BlockDecision.UNKNOWN

        if (pkg == input.ownPackageName) return BlockDecision.EXEMPT
        if (pkg in input.emergencyPackages) return BlockDecision.EXEMPT
        if (pkg in input.launcherPackages) return BlockDecision.EXEMPT

        val isSettings = pkg in SETTINGS_PACKAGES
        if (isSettings) {
            return if (input.blockSettingsInStrictMode) {
                if (input.protectionAvailable) BlockDecision.BLOCK else BlockDecision.PROTECTION_UNAVAILABLE
            } else {
                BlockDecision.EXEMPT
            }
        }

        if (pkg in input.systemExemptPackages) return BlockDecision.EXEMPT

        return when (input.blockingMode) {
            BlockingMode.ALLOWLIST -> when {
                pkg in input.allowedPackages -> BlockDecision.ALLOW
                !input.protectionAvailable -> BlockDecision.PROTECTION_UNAVAILABLE
                else -> BlockDecision.BLOCK
            }
            BlockingMode.BLOCKLIST -> when {
                pkg in input.allowedPackages -> if (input.protectionAvailable) BlockDecision.BLOCK else BlockDecision.PROTECTION_UNAVAILABLE
                else -> BlockDecision.ALLOW
            }
        }
    }
}
