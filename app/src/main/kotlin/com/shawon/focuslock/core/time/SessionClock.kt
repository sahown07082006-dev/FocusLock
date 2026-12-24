package com.shawon.focuslock.core.time

interface SessionClock {
    fun wallTimeMillis(): Long
    fun elapsedRealtimeMillis(): Long
}
