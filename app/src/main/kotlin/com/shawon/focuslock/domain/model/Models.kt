package com.shawon.focuslock.domain.model

enum class AppLanguage {
    SYSTEM,
    ENGLISH,
    BANGLA;

    companion object {
        fun safeValueOf(raw: String?): AppLanguage {
            return entries.firstOrNull { it.name == raw } ?: SYSTEM
        }
    }
}

enum class BlockingMode {
    ALLOWLIST,
    BLOCKLIST;

    companion object {
        fun safeValueOf(raw: String?): BlockingMode {
            return entries.firstOrNull { it.name == raw } ?: ALLOWLIST
        }
    }
}

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

enum class SessionStatus {
    IDLE,
    PREPARING,
    ACTIVE,
    COMPLETED,
    CANCELLED,
    INTERRUPTED,
    RECOVERY_REQUIRED;

    val isTerminal: Boolean
        get() = this == COMPLETED || this == CANCELLED || this == INTERRUPTED

    companion object {
        fun safeValueOf(raw: String?): SessionStatus {
            return entries.firstOrNull { it.name == raw } ?: IDLE
        }
    }
}

enum class SessionExitReason {
    NONE,
    COMPLETED,
    USER_CANCELLED,
    PARACHUTE,
    SYSTEM_INTERRUPTION,
    RECOVERY_FAILURE,
    ROUTINE_END;

    companion object {
        fun safeValueOf(raw: String?): SessionExitReason {
            return entries.firstOrNull { it.name == raw } ?: NONE
        }
    }
}

enum class FocusGoal(val label: String, val suggestedMinutes: Int) {
    STUDY("Study", 45),
    WORK("Work", 50),
    READING("Reading", 30),
    SLEEP("Sleep", 60),
    PERSONAL("Personal time", 25),
    CUSTOM("Custom", 25);

    companion object {
        fun safeValueOf(raw: String?): FocusGoal {
            return entries.firstOrNull { it.name == raw } ?: WORK
        }
    }
}

enum class ProtectionStatus {
    FULL_PROTECTION,
    LIMITED_PROTECTION,
    ACCESSIBILITY_DISABLED,
    USAGE_ACCESS_UNAVAILABLE,
    OVERLAY_PERMISSION_MISSING,
    SERVICE_NOT_RUNNING,
    SESSION_RECOVERY_REQUIRED,
    UNKNOWN;

    val isFullyProtected: Boolean
        get() = this == FULL_PROTECTION
}

data class ProtectionHealth(
    val status: ProtectionStatus = ProtectionStatus.UNKNOWN,
    val accessibilityEnabled: Boolean = false,
    val accessibilityToggledInSettings: Boolean = false,
    val overlayGranted: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val exactAlarmGranted: Boolean = false,
    val serviceRunning: Boolean = false,
    val deviceAdminActive: Boolean = false,
    val batteryOptimizedIgnored: Boolean = false,
    val headline: String = "Checking protection...",
    val detail: String = "Verifying permissions and service state.",
)

enum class RoutineMissedPolicy(val label: String) {
    SKIP("Skip missed routine"),
    RESUME_IF_IN_WINDOW("Start remaining window after reboot");

    companion object {
        fun safeValueOf(raw: String?): RoutineMissedPolicy {
            return entries.firstOrNull { it.name == raw } ?: SKIP
        }
    }
}

enum class RoutineConflictPolicy(val label: String) {
    KEEP_CURRENT_SESSION("Keep active session running"),
    SKIP_NEW_ROUTINE("Skip overlapping routine");

    companion object {
        fun safeValueOf(raw: String?): RoutineConflictPolicy {
            return entries.firstOrNull { it.name == raw } ?: KEEP_CURRENT_SESSION
        }
    }
}

data class SessionRecord(
    val id: String,
    val startWallMs: Long,
    val startElapsedMs: Long,
    val plannedDurationMs: Long,
    val plannedEndWallMs: Long,
    val actualElapsedMs: Long = 0L,
    val completedWallMs: Long? = null,
    val status: SessionStatus = SessionStatus.ACTIVE,
    val exitReason: SessionExitReason = SessionExitReason.NONE,
    val extensionCount: Int = 0,
    val usedParachute: Boolean = false,
    val allowedPackages: Set<String> = emptySet(),
    val routineId: String? = null,
    val dayKey: String,
    val bootCount: Int = -1,
    val blockingMode: BlockingMode = BlockingMode.ALLOWLIST,
    val blockedAttempts: Int = 0,
    val intention: String? = null,
    val strictLocked: Boolean = false,
)

data class Routine(
    val id: String,
    val name: String,
    val startHour: Int,
    val startMinute: Int,
    val durationMinutes: Int,
    val repeatDays: Set<Int>,
    val enabled: Boolean = true,
    val allowedPackages: Set<String> = emptySet(),
    val lastTriggeredDayKey: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val lockedUntilWallMs: Long? = null,
    val blockingMode: BlockingMode = BlockingMode.ALLOWLIST,
) {
    fun isLocked(nowWallMs: Long = System.currentTimeMillis()): Boolean =
        (lockedUntilWallMs ?: 0L) > nowWallMs

    fun lockRemainingMillis(nowWallMs: Long = System.currentTimeMillis()): Long =
        ((lockedUntilWallMs ?: 0L) - nowWallMs).coerceAtLeast(0L)
}

data class DailyFocusSummary(
    val dayKey: String,
    val totalFocusedMs: Long,
    val completedSessions: Int,
    val earlyExitSessions: Int,
    val interruptedSessions: Int,
    val goalMet: Boolean,
)

data class FocusStatistics(
    val todayFocusedMs: Long = 0L,
    val weeklyFocusedMs: Long = 0L,
    val totalFocusedMs: Long = 0L,
    val completedSessions: Int = 0,
    val averageSessionMs: Long = 0L,
    val bestDayKey: String? = null,
    val bestDayMs: Long = 0L,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val towerFloors: Int = 0,
    val qualifyingMinutesPerDay: Int = 15,
    val dailyHistory: List<DailyFocusSummary> = emptyList(),
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val defaultDurationMinutes: Int = 25,
    val dailyGoalMinutes: Int = 60,
    val qualifyingMinutesPerDay: Int = 15,
    val extensionMinutes: Int = 5,
    val dailyExtensionLimit: Int = 2,
    val soundEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val focusGoal: FocusGoal = FocusGoal.WORK,
    val allowedPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet(),
    val blockingMode: BlockingMode = BlockingMode.ALLOWLIST,
    val parachuteTokens: Int = 3,
    val maxParachuteTokens: Int = 3,
    val lastParachuteRefillDayKey: String? = null,
    val usageFallbackEnabled: Boolean = true,
    val strictModeEnabled: Boolean = false,
    val blockSettingsInStrictMode: Boolean = false,
    val powerMenuGuardInStrictMode: Boolean = false,
    val notificationShadeGuardInStrictMode: Boolean = false,
    val lockScreenOnTamperInStrictMode: Boolean = false,
    val stealthModeNoFgs: Boolean = false,
    val exitCooldownSeconds: Int = 15,
    val routineMissedPolicy: RoutineMissedPolicy = RoutineMissedPolicy.SKIP,
    val routineConflictPolicy: RoutineConflictPolicy = RoutineConflictPolicy.KEEP_CURRENT_SESSION,
    val autoToursEnabled: Boolean = true,
    val autoUpdateCheckEnabled: Boolean = true,
    val lastUpdateCheckMs: Long = 0L,
    val dismissedUpdateVersion: String? = null,
)

data class ActiveSessionSnapshot(
    val record: SessionRecord? = null,
    val remainingMillis: Long = 0L,
    val elapsedMillis: Long = 0L,
    val progress: Float = 0f,
    val extensionsUsedToday: Int = 0,
    val isRunning: Boolean = false,
    val needsRecovery: Boolean = false,
    val lastCompletedRecord: SessionRecord? = null,
    val startError: String? = null,
    val interruptionNotice: String? = null,
)
