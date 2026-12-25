package com.shawon.focuslock

import com.shawon.focuslock.blocking.BlockDecision
import com.shawon.focuslock.blocking.BlockDecisionEngine
import com.shawon.focuslock.blocking.BlockEvaluationInput
import com.shawon.focuslock.domain.model.BlockingMode
import org.junit.Assert.assertEquals
import org.junit.Test

class BlockDecisionEngineTest {

    private fun baseInput(
        pkg: String?,
        mode: BlockingMode = BlockingMode.ALLOWLIST,
        allowed: Set<String> = emptySet(),
        strictSettings: Boolean = false,
        protectionAvailable: Boolean = true,
        sessionActive: Boolean = true,
    ) = BlockEvaluationInput(
        sessionActive = sessionActive,
        foregroundPackage = pkg,
        ownPackageName = "com.shawon.focuslock",
        allowedPackages = allowed,
        launcherPackages = setOf("com.google.android.apps.nexuslauncher"),
        emergencyPackages = setOf("com.google.android.dialer"),
        systemExemptPackages = setOf("com.android.systemui"),
        protectionAvailable = protectionAvailable,
        blockSettingsInStrictMode = strictSettings,
        blockingMode = mode,
    )

    @Test
    fun inactiveSessionAllowsEverything() {
        assertEquals(BlockDecision.ALLOW, BlockDecisionEngine.evaluate(baseInput("com.instagram.android", sessionActive = false)))
    }

    @Test
    fun allowlistBlocksUnlistedAndAllowsSelected() {
        assertEquals(BlockDecision.BLOCK, BlockDecisionEngine.evaluate(baseInput("com.instagram.android", allowed = setOf("com.notes"))))
        assertEquals(BlockDecision.ALLOW, BlockDecisionEngine.evaluate(baseInput("com.notes", allowed = setOf("com.notes"))))
    }

    @Test
    fun blocklistBlocksOnlySelectedApps() {
        assertEquals(BlockDecision.BLOCK, BlockDecisionEngine.evaluate(baseInput("com.youtube", mode = BlockingMode.BLOCKLIST, allowed = setOf("com.youtube"))))
        assertEquals(BlockDecision.ALLOW, BlockDecisionEngine.evaluate(baseInput("com.notes", mode = BlockingMode.BLOCKLIST, allowed = setOf("com.youtube"))))
    }

    @Test
    fun exemptPackagesStayOpen() {
        assertEquals(BlockDecision.EXEMPT, BlockDecisionEngine.evaluate(baseInput("com.shawon.focuslock")))
        assertEquals(BlockDecision.EXEMPT, BlockDecisionEngine.evaluate(baseInput("com.google.android.dialer")))
        assertEquals(BlockDecision.EXEMPT, BlockDecisionEngine.evaluate(baseInput("com.google.android.apps.nexuslauncher")))
    }

    @Test
    fun settingsBlockedOnlyWhenStrictSettingsEnabled() {
        assertEquals(BlockDecision.EXEMPT, BlockDecisionEngine.evaluate(baseInput("com.android.settings", strictSettings = false)))
        assertEquals(BlockDecision.BLOCK, BlockDecisionEngine.evaluate(baseInput("com.android.settings", strictSettings = true)))
    }

    @Test
    fun protectionUnavailableReportedWhenBlockingRequired() {
        assertEquals(
            BlockDecision.PROTECTION_UNAVAILABLE,
            BlockDecisionEngine.evaluate(baseInput("com.instagram.android", protectionAvailable = false)),
        )
    }
}
