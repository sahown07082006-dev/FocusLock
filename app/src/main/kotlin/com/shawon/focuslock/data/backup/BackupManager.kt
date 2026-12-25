package com.shawon.focuslock.data.backup

import com.shawon.focuslock.core.common.AppJson
import com.shawon.focuslock.data.local.datastore.PreferencesStore
import com.shawon.focuslock.data.repository.RoutineRepository
import com.shawon.focuslock.data.repository.SessionRepository
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.Routine
import com.shawon.focuslock.domain.model.SessionExitReason
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus
import com.shawon.focuslock.scheduler.routines.RoutineSchedulerEngine
import com.shawon.focuslock.session.ProtectionStatusManager
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class BackupManager(
    private val preferencesStore: PreferencesStore,
    private val routineRepository: RoutineRepository,
    private val sessionRepository: SessionRepository,
    private val routineSchedulerEngine: RoutineSchedulerEngine,
    private val protectionStatusManager: ProtectionStatusManager,
) {
    fun hasActiveLockOrSession(nowWallMs: Long = System.currentTimeMillis()): Boolean {
        val anyRoutineLocked = routineRepository.routines.value.any { it.isLocked(nowWallMs) }
        val activeSession = sessionRepository.getActiveOrRecoverySession()?.status?.isTerminal == false
        return anyRoutineLocked || activeSession
    }

    fun exportJson(): String {
        val routines = routineRepository.routines.value
        val allSessions = sessionRepository.history.value
        val terminalSessions = allSessions.filter { it.status.isTerminal }
        return JSONObject().apply {
            put("app", "FocusLock")
            put("version", 3)
            put("preferences", preferencesStore.exportToJson())
            put("sessionsCount", terminalSessions.size)
            put("sessions", JSONArray().apply {
                terminalSessions.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("startWallMs", s.startWallMs)
                        put("startElapsedMs", s.startElapsedMs)
                        put("plannedDurationMs", s.plannedDurationMs)
                        put("plannedEndWallMs", s.plannedEndWallMs)
                        put("actualElapsedMs", s.actualElapsedMs)
                        if (s.completedWallMs != null) put("completedWallMs", s.completedWallMs)
                        put("status", s.status.name)
                        put("exitReason", s.exitReason.name)
                        put("extensionCount", s.extensionCount)
                        put("usedParachute", s.usedParachute)
                        put("allowedPackages", AppJson.encodeStringSet(s.allowedPackages))
                        if (s.routineId != null) put("routineId", s.routineId)
                        put("dayKey", s.dayKey)
                        put("bootCount", s.bootCount)
                        put("blockingMode", s.blockingMode.name)
                        put("blockedAttempts", s.blockedAttempts)
                        if (!s.intention.isNullOrBlank()) put("intention", s.intention)
                        put("strictLocked", s.strictLocked)
                    })
                }
            })
            put("routines", JSONArray().apply {
                routines.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("startHour", r.startHour)
                        put("startMinute", r.startMinute)
                        put("durationMinutes", r.durationMinutes)
                        put("repeatDays", AppJson.encodeIntSet(r.repeatDays))
                        put("allowedPackages", AppJson.encodeStringSet(r.allowedPackages))
                        put("blockingMode", r.blockingMode.name)
                        put("enabled", r.enabled)
                        if (r.lockedUntilWallMs != null) put("lockedUntilWallMs", r.lockedUntilWallMs)
                    })
                }
            })
        }.toString(2)
    }

    fun importJson(
        raw: String,
        strictLocked: Boolean = false,
        essentialLocked: Boolean = false,
    ): Result<String> {
        return try {
            val root = JSONObject(raw)
            val now = System.currentTimeMillis()
            val lockedOrActive = hasActiveLockOrSession(now)
            val enforceStrict = strictLocked || lockedOrActive
            val enforceEssentials = essentialLocked || lockedOrActive

            val prev = preferencesStore.current()
            root.optJSONObject("preferences")?.let { preferencesStore.importFromJson(it) }
            if (enforceStrict || enforceEssentials) {
                preferencesStore.update { imported ->
                    imported.copy(
                        strictModeEnabled = if (enforceStrict) (prev.strictModeEnabled || imported.strictModeEnabled) else imported.strictModeEnabled,
                        blockSettingsInStrictMode = if (enforceStrict) (prev.blockSettingsInStrictMode || imported.blockSettingsInStrictMode) else imported.blockSettingsInStrictMode,
                        powerMenuGuardInStrictMode = if (enforceStrict) (prev.powerMenuGuardInStrictMode || imported.powerMenuGuardInStrictMode) else imported.powerMenuGuardInStrictMode,
                        notificationShadeGuardInStrictMode = if (enforceStrict) (prev.notificationShadeGuardInStrictMode || imported.notificationShadeGuardInStrictMode) else imported.notificationShadeGuardInStrictMode,
                        lockScreenOnTamperInStrictMode = if (enforceStrict) (prev.lockScreenOnTamperInStrictMode || imported.lockScreenOnTamperInStrictMode) else imported.lockScreenOnTamperInStrictMode,
                        usageFallbackEnabled = if (enforceStrict) (prev.usageFallbackEnabled || imported.usageFallbackEnabled) else imported.usageFallbackEnabled,
                        stealthModeNoFgs = if (enforceStrict) prev.stealthModeNoFgs else imported.stealthModeNoFgs,
                        exitCooldownSeconds = if (enforceStrict) maxOf(prev.exitCooldownSeconds, imported.exitCooldownSeconds) else imported.exitCooldownSeconds,
                        blockingMode = if (enforceStrict || enforceEssentials) prev.blockingMode else imported.blockingMode,
                        allowedPackages = if (enforceEssentials) imported.allowedPackages.intersect(prev.allowedPackages) else imported.allowedPackages,
                        blockedPackages = if (enforceEssentials) imported.blockedPackages.union(prev.blockedPackages) else imported.blockedPackages,
                        dailyExtensionLimit = if (enforceEssentials) minOf(prev.dailyExtensionLimit, imported.dailyExtensionLimit) else imported.dailyExtensionLimit,
                    )
                }
            }

            val arr = root.optJSONArray("routines")
            var importedRoutines = 0
            if (arr != null) {
                val existingById = routineRepository.routines.value.associateBy { it.id }
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val existing = existingById[id]
                    if (existing != null && existing.isLocked(now)) continue

                    val lockedUntil = if (obj.has("lockedUntilWallMs") && !obj.isNull("lockedUntilWallMs")) {
                        obj.optLong("lockedUntilWallMs").takeIf { it > now }
                    } else {
                        null
                    }
                    val routine = Routine(
                        id = id,
                        name = obj.optString("name", "Focus Routine"),
                        startHour = obj.optInt("startHour", 9).coerceIn(0, 23),
                        startMinute = obj.optInt("startMinute", 0).coerceIn(0, 59),
                        durationMinutes = obj.optInt("durationMinutes", 45).coerceIn(5, 720),
                        repeatDays = AppJson.decodeIntSet(obj.optString("repeatDays", null))
                            .ifEmpty { setOf(1, 2, 3, 4, 5) },
                        enabled = if (lockedUntil != null) true else obj.optBoolean("enabled", true),
                        allowedPackages = AppJson.decodeStringSet(obj.optString("allowedPackages", null)),
                        blockingMode = BlockingMode.safeValueOf(obj.optString("blockingMode", BlockingMode.ALLOWLIST.name)),
                        lockedUntilWallMs = lockedUntil,
                    )
                    routineRepository.saveRoutine(routine)
                    importedRoutines += 1
                }
                routineSchedulerEngine.scheduleAllEnabled()
            }
            val sessionsArr = root.optJSONArray("sessions")
            var importedSessions = 0
            if (sessionsArr != null) {
                for (i in 0 until sessionsArr.length()) {
                    val obj = sessionsArr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    if (id.isEmpty() || sessionRepository.getSessionById(id) != null) continue
                    val status = SessionStatus.safeValueOf(obj.optString("status", SessionStatus.COMPLETED.name))
                    if (!status.isTerminal) continue
                    val startWall = obj.optLong("startWallMs", 0L)
                    val plannedDur = obj.optLong("plannedDurationMs", 0L).coerceAtLeast(0L)
                    val actualElapsed = obj.optLong("actualElapsedMs", 0L).coerceAtLeast(0L)
                    val dayKey = obj.optString("dayKey").trim()
                    if (startWall <= 0L || dayKey.isEmpty()) continue
                    val completedWall = if (obj.has("completedWallMs") && !obj.isNull("completedWallMs")) {
                        obj.optLong("completedWallMs")
                    } else null
                    val routineId = if (obj.has("routineId") && !obj.isNull("routineId")) {
                        obj.optString("routineId").takeIf { it.isNotBlank() }
                    } else null
                    val record = SessionRecord(
                        id = id,
                        startWallMs = startWall,
                        startElapsedMs = obj.optLong("startElapsedMs", 0L),
                        plannedDurationMs = plannedDur,
                        plannedEndWallMs = obj.optLong("plannedEndWallMs", startWall + plannedDur),
                        actualElapsedMs = actualElapsed,
                        completedWallMs = completedWall,
                        status = status,
                        exitReason = SessionExitReason.safeValueOf(obj.optString("exitReason", SessionExitReason.COMPLETED.name)),
                        extensionCount = obj.optInt("extensionCount", 0).coerceAtLeast(0),
                        usedParachute = obj.optBoolean("usedParachute", false),
                        allowedPackages = AppJson.decodeStringSet(obj.optString("allowedPackages", null)),
                        routineId = routineId,
                        dayKey = dayKey,
                        bootCount = obj.optInt("bootCount", -1),
                        blockingMode = BlockingMode.safeValueOf(obj.optString("blockingMode", BlockingMode.ALLOWLIST.name)),
                        blockedAttempts = obj.optInt("blockedAttempts", 0).coerceAtLeast(0),
                        intention = if (obj.has("intention") && !obj.isNull("intention")) obj.optString("intention").takeIf { it.isNotBlank() } else null,
                        strictLocked = obj.optBoolean("strictLocked", false),
                    )
                    sessionRepository.saveSession(record)
                    importedSessions += 1
                }
                if (importedSessions > 0) {
                    sessionRepository.refreshHistory()
                }
            }
            protectionStatusManager.refresh()
            Result.success("Restored preferences, $importedRoutines routine(s), and $importedSessions session(s).")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun wipeAllLocalData(uninstallLocked: Boolean = false): Boolean {
        if (uninstallLocked || hasActiveLockOrSession()) {
            return false
        }
        routineRepository.routines.value.forEach { routineSchedulerEngine.cancelRoutine(it.id) }
        routineRepository.clearAll()
        sessionRepository.clearAll()
        preferencesStore.resetAll()
        protectionStatusManager.refresh()
        return true
    }
}
