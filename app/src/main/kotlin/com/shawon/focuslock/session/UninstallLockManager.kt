package com.shawon.focuslock.session

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists a standalone timed Uninstall / Device-Admin lock that operates even when
 * no focus session is active. While active, the lock can only be extended, never shortened.
 */
object UninstallLockManager {

    private const val PREFS_NAME = "focuslock_uninstall_lock"
    private const val KEY_LOCK_UNTIL_WALL_MS = "uninstall_lock_until_wall_ms"
    private const val MAX_LOCK_MINUTES = 90 * 24 * 60

    @Volatile
    private var cachedLockUntilMs: Long = -1L

    private val _lockUntilWallMs = MutableStateFlow(0L)
    val lockUntilWallMs: StateFlow<Long> = _lockUntilWallMs.asStateFlow()

    fun getLockUntilWallMs(context: Context): Long {
        if (cachedLockUntilMs < 0L) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getLong(KEY_LOCK_UNTIL_WALL_MS, 0L)
            cachedLockUntilMs = saved
            _lockUntilWallMs.value = saved
        }
        return cachedLockUntilMs
    }

    fun isLocked(context: Context, nowWallMs: Long = System.currentTimeMillis()): Boolean {
        return getLockUntilWallMs(context) > nowWallMs
    }

    fun remainingMillis(context: Context, nowWallMs: Long = System.currentTimeMillis()): Long {
        return (getLockUntilWallMs(context) - nowWallMs).coerceAtLeast(0L)
    }

    /**
     * If unlocked, locks from now for [minutes].
     * If already locked, extends the existing lock end timestamp by [minutes].
     */
    fun lockForMinutes(context: Context, minutes: Int): Long {
        val now = System.currentTimeMillis()
        val current = getLockUntilWallMs(context)
        val safeMinutes = minutes.coerceIn(15, MAX_LOCK_MINUTES)
        val base = maxOf(now, current)
        val maxCap = now + MAX_LOCK_MINUTES * 60_000L
        val target = (base + safeMinutes * 60_000L).coerceAtMost(maxCap)
        return extendToWallMs(context, target)
    }

    fun extendToWallMs(context: Context, targetWallMs: Long): Long {
        val current = getLockUntilWallMs(context)
        val next = maxOf(current, targetWallMs)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LOCK_UNTIL_WALL_MS, next).commit()
        cachedLockUntilMs = next
        _lockUntilWallMs.value = next
        return next
    }
}
