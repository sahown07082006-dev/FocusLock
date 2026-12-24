package com.shawon.focuslock.session

import android.content.Context
import com.shawon.focuslock.domain.model.Routine

data class CommitmentLockState(
    val uninstallLocked: Boolean = false,
    val anyRoutineLocked: Boolean = false,
    val strictSessionActive: Boolean = false,
    val anySessionActive: Boolean = false,
) {
    /** Cannot turn OFF or weaken Strict Mode guards / exit cooldown. */
    val isStrictModeLocked: Boolean
        get() = uninstallLocked || anyRoutineLocked || strictSessionActive

    /** Cannot wipe all local data or overwrite locked settings. */
    val isDestructiveDataLocked: Boolean
        get() = uninstallLocked || anyRoutineLocked || anySessionActive

    /** Cannot add new apps to default Essential Apps or raise daily extensions. */
    val isEssentialExpansionLocked: Boolean
        get() = anyRoutineLocked || anySessionActive
}

object CommitmentGuard {
    fun evaluate(
        context: Context,
        routines: List<Routine>,
        isSessionActive: Boolean,
        strictModeEnabled: Boolean,
        nowWallMs: Long = System.currentTimeMillis(),
    ): CommitmentLockState {
        return CommitmentLockState(
            uninstallLocked = UninstallLockManager.isLocked(context, nowWallMs),
            anyRoutineLocked = routines.any { it.isLocked(nowWallMs) },
            strictSessionActive = isSessionActive && strictModeEnabled,
            anySessionActive = isSessionActive,
        )
    }
}
