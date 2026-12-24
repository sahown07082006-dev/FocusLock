package com.shawon.focuslock.data.backup

import com.shawon.focuslock.core.common.AppJson
import com.shawon.focuslock.data.local.datastore.PreferencesStore
import com.shawon.focuslock.data.repository.RoutineRepository
import com.shawon.focuslock.data.repository.SessionRepository
import com.shawon.focuslock.domain.model.Routine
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
        val historyCount = sessionRepository.history.value.size
        return JSONObject().apply {
            put("app", "FocusLock")
            put("version", 2)
            put("preferences", preferencesStore.exportToJson())
            put("sessionsCount", historyCount)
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
                        allowedPackages = if (enforceEssentials) imported.allowedPackages.intersect(prev.allowedPackages) else imported.allowedPackages,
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
                        lockedUntilWallMs = lockedUntil,
                    )
                    routineRepository.saveRoutine(routine)
                    importedRoutines += 1
                }
                routineSchedulerEngine.scheduleAllEnabled()
            }
            protectionStatusManager.refresh()
            Result.success("Restored preferences and $importedRoutines routine(s).")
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
