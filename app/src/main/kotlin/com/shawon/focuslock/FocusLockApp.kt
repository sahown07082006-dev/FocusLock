package com.shawon.focuslock

import android.app.Application
import android.content.ComponentCallbacks2
import com.shawon.focuslock.di.AppContainer

class FocusLockApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.warmUpAsync()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::container.isInitialized && level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            container.installedAppsRepository.trimMemory()
        }
    }

    companion object {
        fun containerOf(app: Application): AppContainer {
            return (app as FocusLockApp).container
        }
    }
}
