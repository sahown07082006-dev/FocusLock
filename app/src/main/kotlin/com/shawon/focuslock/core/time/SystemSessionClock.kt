package com.shawon.focuslock.core.time

import android.os.SystemClock

object SystemSessionClock : SessionClock {
    override fun wallTimeMillis(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
}
