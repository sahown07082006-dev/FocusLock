package com.shawon.focuslock

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import com.shawon.focuslock.core.navigation.FocusLockRoot
import com.shawon.focuslock.core.permissions.PermissionManager

class MainActivity : ComponentActivity() {

    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val container = (application as FocusLockApp).container

        setContent {
            val tick by resumeTick
            FocusLockRoot(container = container, resumeTick = tick)
        }
    }

    override fun onResume() {
        super.onResume()
        PermissionManager.cancelPendingAutoReturn()
        val container = (application as FocusLockApp).container
        container.preferencesStore.maybeRefillDailyParachute()
        container.sessionCoordinator.syncOnResume()
        container.protectionStatusManager.refresh()
        resumeTick.intValue += 1
    }
}
