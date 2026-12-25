package com.shawon.focuslock

import com.shawon.focuslock.core.update.AppUpdater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterVersionTest {
    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(AppUpdater.isNewerVersion("1.6", "1.5"))
        assertTrue(AppUpdater.isNewerVersion("1.5.1", "1.5"))
        assertTrue(AppUpdater.isNewerVersion("2.0", "1.9.9"))
        assertFalse(AppUpdater.isNewerVersion("1.5", "1.5.0"))
        assertFalse(AppUpdater.isNewerVersion("1.4.9", "1.5"))
    }
}
