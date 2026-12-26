package com.shawon.focuslock.services

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.MainActivity
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.BlockingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FocusTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        unlockAndRun {
            val app = application as? FocusLockApp ?: return@unlockAndRun
            val container = app.container
            if (container.sessionCoordinator.isSessionActive()) {
                openMainApp()
                return@unlockAndRun
            }
            val prefs = container.preferencesStore.current()
            val hasBlocking = PermissionManager.isAccessibilityEnabledInSettings(this) ||
                PermissionManager.isUsageAccessGranted(this)
            val emptyBlocklist = prefs.blockingMode == BlockingMode.BLOCKLIST && prefs.blockedPackages.isEmpty()
            if (!hasBlocking || emptyBlocklist || container.sessionCoordinator.state.value.needsRecovery) {
                openMainApp()
                return@unlockAndRun
            }
            val durationMin = prefs.defaultDurationMinutes.coerceIn(5, 720)
            scope.launch {
                container.sessionCoordinator.startSession(durationMin)
                refreshTile()
            }
            qsTile?.let { tile ->
                tile.state = Tile.STATE_ACTIVE
                tile.label = "FocusLock"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "${durationMin}m"
                }
                tile.updateTile()
            }
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val container = (application as? FocusLockApp)?.container ?: return
        val active = container.sessionCoordinator.isSessionActive()
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "FocusLock"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (active) {
                TimeUtils.formatCountdown(container.sessionCoordinator.currentRemainingMillis())
            } else {
                val mins = container.preferencesStore.current().defaultDurationMinutes
                "Start ${mins}m"
            }
        }
        tile.updateTile()
    }

    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
