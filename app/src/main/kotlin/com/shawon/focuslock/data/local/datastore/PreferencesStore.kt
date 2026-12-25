package com.shawon.focuslock.data.local.datastore

import android.content.Context
import android.content.SharedPreferences
import com.shawon.focuslock.core.common.AppJson
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.FocusGoal
import com.shawon.focuslock.domain.model.RoutineConflictPolicy
import com.shawon.focuslock.domain.model.RoutineMissedPolicy
import com.shawon.focuslock.domain.model.AppLanguage
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.ThemeMode
import com.shawon.focuslock.domain.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

class PreferencesStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()
    private val _preferences = MutableStateFlow(readAll())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    fun current(): UserPreferences = _preferences.value

    fun update(transform: (UserPreferences) -> UserPreferences): UserPreferences {
        return synchronized(lock) {
            val next = transform(readAll())
            writeAll(next, commitSync = false)
            _preferences.value = next
            next
        }
    }

    fun consumeParachuteToken(): Boolean {
        return synchronized(lock) {
            maybeRefillLocked()
            val current = readAll()
            if (current.parachuteTokens <= 0) return@synchronized false
            val updated = current.copy(parachuteTokens = current.parachuteTokens - 1)
            writeAll(updated, commitSync = true)
            _preferences.value = updated
            true
        }
    }

    fun maybeRefillDailyParachute(todayKey: String = TimeUtils.todayDayKey()) {
        if (_preferences.value.lastParachuteRefillDayKey == todayKey) return
        synchronized(lock) { maybeRefillLocked(todayKey) }
    }

    private fun maybeRefillLocked(todayKey: String = TimeUtils.todayDayKey()) {
        val current = readAll()
        val lastRefill = current.lastParachuteRefillDayKey
        if (lastRefill == null) {
            val updated = current.copy(lastParachuteRefillDayKey = todayKey)
            writeAll(updated, commitSync = false)
            _preferences.value = updated
            return
        }
        if (lastRefill < todayKey && current.parachuteTokens < current.maxParachuteTokens) {
            val updated = current.copy(
                parachuteTokens = (current.parachuteTokens + 1).coerceAtMost(current.maxParachuteTokens),
                lastParachuteRefillDayKey = todayKey,
            )
            writeAll(updated, commitSync = false)
            _preferences.value = updated
        } else if (lastRefill < todayKey) {
            val updated = current.copy(lastParachuteRefillDayKey = todayKey)
            writeAll(updated, commitSync = false)
            _preferences.value = updated
        }
    }

    fun setActiveSessionId(sessionId: String?) {
        synchronized(lock) {
            val editor = prefs.edit()
            if (sessionId != null) editor.putString(KEY_ACTIVE_SESSION_ID, sessionId)
            else editor.remove(KEY_ACTIVE_SESSION_ID)
            editor.commit()
        }
    }

    fun getActiveSessionId(): String? = prefs.getString(KEY_ACTIVE_SESSION_ID, null)

    fun resetAll(): UserPreferences {
        return synchronized(lock) {
            prefs.edit().clear().commit()
            val fresh = UserPreferences(lastParachuteRefillDayKey = TimeUtils.todayDayKey())
            writeAll(fresh, commitSync = true)
            _preferences.value = fresh
            fresh
        }
    }

    fun exportToJson(): JSONObject {
        val p = current()
        return JSONObject().apply {
            put("themeMode", p.themeMode.name)
            put("language", p.language.name)
            put("hapticsEnabled", p.hapticsEnabled)
            put("animationsEnabled", p.animationsEnabled)
            put("defaultDurationMinutes", p.defaultDurationMinutes)
            put("dailyGoalMinutes", p.dailyGoalMinutes)
            put("qualifyingMinutesPerDay", p.qualifyingMinutesPerDay)
            put("extensionMinutes", p.extensionMinutes)
            put("dailyExtensionLimit", p.dailyExtensionLimit)
            put("soundEnabled", p.soundEnabled)
            put("onboardingCompleted", p.onboardingCompleted)
            put("focusGoal", p.focusGoal.name)
            put("allowedPackages", AppJson.encodeStringSet(p.allowedPackages))
            put("blockedPackages", AppJson.encodeStringSet(p.blockedPackages))
            put("blockingMode", p.blockingMode.name)
            put("parachuteTokens", p.parachuteTokens)
            put("maxParachuteTokens", p.maxParachuteTokens)
            put("usageFallbackEnabled", p.usageFallbackEnabled)
            put("strictModeEnabled", p.strictModeEnabled)
            put("blockSettingsInStrictMode", p.blockSettingsInStrictMode)
            put("powerMenuGuardInStrictMode", p.powerMenuGuardInStrictMode)
            put("notificationShadeGuardInStrictMode", p.notificationShadeGuardInStrictMode)
            put("lockScreenOnTamperInStrictMode", p.lockScreenOnTamperInStrictMode)
            put("stealthModeNoFgs", p.stealthModeNoFgs)
            put("exitCooldownSeconds", p.exitCooldownSeconds)
            put("routineMissedPolicy", p.routineMissedPolicy.name)
            put("routineConflictPolicy", p.routineConflictPolicy.name)
            put("autoToursEnabled", p.autoToursEnabled)
            put("autoUpdateCheckEnabled", p.autoUpdateCheckEnabled)
        }
    }

    fun importFromJson(obj: JSONObject) {
        update { prev ->
            prev.copy(
                themeMode = safeTheme(obj.optString("themeMode", prev.themeMode.name)),
                language = AppLanguage.safeValueOf(obj.optString("language", prev.language.name)),
                hapticsEnabled = obj.optBoolean("hapticsEnabled", prev.hapticsEnabled),
                animationsEnabled = obj.optBoolean("animationsEnabled", prev.animationsEnabled),
                defaultDurationMinutes = obj.optInt("defaultDurationMinutes", prev.defaultDurationMinutes).coerceIn(1, 720),
                dailyGoalMinutes = obj.optInt("dailyGoalMinutes", prev.dailyGoalMinutes).coerceIn(5, 720),
                qualifyingMinutesPerDay = obj.optInt("qualifyingMinutesPerDay", prev.qualifyingMinutesPerDay).coerceIn(1, 180),
                extensionMinutes = obj.optInt("extensionMinutes", prev.extensionMinutes).coerceIn(1, 60),
                dailyExtensionLimit = obj.optInt("dailyExtensionLimit", prev.dailyExtensionLimit).coerceIn(0, 10),
                soundEnabled = obj.optBoolean("soundEnabled", prev.soundEnabled),
                onboardingCompleted = obj.optBoolean("onboardingCompleted", prev.onboardingCompleted),
                focusGoal = FocusGoal.safeValueOf(obj.optString("focusGoal", prev.focusGoal.name)),
                allowedPackages = AppJson.decodeStringSet(obj.optString("allowedPackages", null)),
                blockedPackages = AppJson.decodeStringSet(obj.optString("blockedPackages", null)),
                blockingMode = BlockingMode.safeValueOf(obj.optString("blockingMode", prev.blockingMode.name)),
                parachuteTokens = obj.optInt("parachuteTokens", prev.parachuteTokens).coerceIn(0, 10),
                maxParachuteTokens = obj.optInt("maxParachuteTokens", prev.maxParachuteTokens).coerceIn(1, 10),
                usageFallbackEnabled = obj.optBoolean("usageFallbackEnabled", prev.usageFallbackEnabled),
                strictModeEnabled = obj.optBoolean("strictModeEnabled", prev.strictModeEnabled),
                blockSettingsInStrictMode = obj.optBoolean("blockSettingsInStrictMode", prev.blockSettingsInStrictMode),
                powerMenuGuardInStrictMode = obj.optBoolean("powerMenuGuardInStrictMode", prev.powerMenuGuardInStrictMode),
                notificationShadeGuardInStrictMode = obj.optBoolean("notificationShadeGuardInStrictMode", prev.notificationShadeGuardInStrictMode),
                lockScreenOnTamperInStrictMode = obj.optBoolean("lockScreenOnTamperInStrictMode", prev.lockScreenOnTamperInStrictMode),
                stealthModeNoFgs = obj.optBoolean("stealthModeNoFgs", prev.stealthModeNoFgs),
                exitCooldownSeconds = obj.optInt("exitCooldownSeconds", prev.exitCooldownSeconds).coerceIn(0, 60),
                routineMissedPolicy = RoutineMissedPolicy.safeValueOf(obj.optString("routineMissedPolicy", prev.routineMissedPolicy.name)),
                routineConflictPolicy = RoutineConflictPolicy.safeValueOf(obj.optString("routineConflictPolicy", prev.routineConflictPolicy.name)),
                autoToursEnabled = obj.optBoolean("autoToursEnabled", prev.autoToursEnabled),
                autoUpdateCheckEnabled = obj.optBoolean("autoUpdateCheckEnabled", prev.autoUpdateCheckEnabled),
            )
        }
    }

    private fun readAll(): UserPreferences {
        return UserPreferences(
            themeMode = safeTheme(prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)),
            language = AppLanguage.safeValueOf(prefs.getString(KEY_LANGUAGE, AppLanguage.SYSTEM.name)),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            animationsEnabled = prefs.getBoolean(KEY_ANIMATIONS, true),
            defaultDurationMinutes = prefs.getInt(KEY_DEFAULT_DURATION, 25).coerceIn(1, 720),
            dailyGoalMinutes = prefs.getInt(KEY_DAILY_GOAL, 60).coerceIn(5, 720),
            qualifyingMinutesPerDay = prefs.getInt(KEY_QUALIFYING_MIN, 15).coerceIn(1, 180),
            extensionMinutes = prefs.getInt(KEY_EXT_MINUTES, 5).coerceIn(1, 60),
            dailyExtensionLimit = prefs.getInt(KEY_EXT_LIMIT, 2).coerceIn(0, 10),
            soundEnabled = prefs.getBoolean(KEY_SOUND, false),
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
            focusGoal = FocusGoal.safeValueOf(prefs.getString(KEY_FOCUS_GOAL, FocusGoal.WORK.name)),
            allowedPackages = AppJson.decodeStringSet(prefs.getString(KEY_ALLOWED_PACKAGES, null)),
            blockedPackages = AppJson.decodeStringSet(prefs.getString(KEY_BLOCKED_PACKAGES, null)),
            blockingMode = BlockingMode.safeValueOf(prefs.getString(KEY_BLOCKING_MODE, BlockingMode.ALLOWLIST.name)),
            parachuteTokens = prefs.getInt(KEY_PARACHUTE_TOKENS, 3).coerceIn(0, 10),
            maxParachuteTokens = prefs.getInt(KEY_MAX_PARACHUTE_TOKENS, 3).coerceIn(1, 10),
            lastParachuteRefillDayKey = prefs.getString(KEY_PARACHUTE_REFILL_DAY, null),
            usageFallbackEnabled = prefs.getBoolean(KEY_USAGE_FALLBACK, true),
            strictModeEnabled = prefs.getBoolean(KEY_STRICT_MODE, false),
            blockSettingsInStrictMode = prefs.getBoolean(KEY_BLOCK_SETTINGS_STRICT, false),
            powerMenuGuardInStrictMode = prefs.getBoolean(KEY_POWER_MENU_GUARD, false),
            notificationShadeGuardInStrictMode = prefs.getBoolean(KEY_SHADE_GUARD, false),
            lockScreenOnTamperInStrictMode = prefs.getBoolean(KEY_TAMPER_LOCK_SCREEN, false),
            stealthModeNoFgs = prefs.getBoolean(KEY_STEALTH_NO_FGS, false),
            exitCooldownSeconds = prefs.getInt(KEY_EXIT_COOLDOWN_SEC, 15).coerceIn(0, 60),
            routineMissedPolicy = RoutineMissedPolicy.safeValueOf(
                prefs.getString(KEY_ROUTINE_MISSED_POLICY, RoutineMissedPolicy.SKIP.name),
            ),
            routineConflictPolicy = RoutineConflictPolicy.safeValueOf(
                prefs.getString(KEY_ROUTINE_CONFLICT_POLICY, RoutineConflictPolicy.KEEP_CURRENT_SESSION.name),
            ),
            autoToursEnabled = prefs.getBoolean(KEY_AUTO_TOURS, true),
            autoUpdateCheckEnabled = prefs.getBoolean(KEY_AUTO_UPDATE_CHECK, true),
            lastUpdateCheckMs = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L),
            dismissedUpdateVersion = prefs.getString(KEY_DISMISSED_UPDATE_VER, null),
        )
    }

    private fun writeAll(p: UserPreferences, commitSync: Boolean) {
        val editor = prefs.edit()
            .putString(KEY_THEME_MODE, p.themeMode.name)
            .putString(KEY_LANGUAGE, p.language.name)
            .putBoolean(KEY_HAPTICS, p.hapticsEnabled)
            .putBoolean(KEY_ANIMATIONS, p.animationsEnabled)
            .putInt(KEY_DEFAULT_DURATION, p.defaultDurationMinutes)
            .putInt(KEY_DAILY_GOAL, p.dailyGoalMinutes)
            .putInt(KEY_QUALIFYING_MIN, p.qualifyingMinutesPerDay)
            .putInt(KEY_EXT_MINUTES, p.extensionMinutes)
            .putInt(KEY_EXT_LIMIT, p.dailyExtensionLimit)
            .putBoolean(KEY_SOUND, p.soundEnabled)
            .putBoolean(KEY_ONBOARDING_DONE, p.onboardingCompleted)
            .putString(KEY_FOCUS_GOAL, p.focusGoal.name)
            .putString(KEY_ALLOWED_PACKAGES, AppJson.encodeStringSet(p.allowedPackages))
            .putString(KEY_BLOCKED_PACKAGES, AppJson.encodeStringSet(p.blockedPackages))
            .putString(KEY_BLOCKING_MODE, p.blockingMode.name)
            .putInt(KEY_PARACHUTE_TOKENS, p.parachuteTokens)
            .putInt(KEY_MAX_PARACHUTE_TOKENS, p.maxParachuteTokens)
            .putBoolean(KEY_USAGE_FALLBACK, p.usageFallbackEnabled)
            .putBoolean(KEY_STRICT_MODE, p.strictModeEnabled)
            .putBoolean(KEY_BLOCK_SETTINGS_STRICT, p.blockSettingsInStrictMode)
            .putBoolean(KEY_POWER_MENU_GUARD, p.powerMenuGuardInStrictMode)
            .putBoolean(KEY_SHADE_GUARD, p.notificationShadeGuardInStrictMode)
            .putBoolean(KEY_TAMPER_LOCK_SCREEN, p.lockScreenOnTamperInStrictMode)
            .putBoolean(KEY_STEALTH_NO_FGS, p.stealthModeNoFgs)
            .putInt(KEY_EXIT_COOLDOWN_SEC, p.exitCooldownSeconds)
            .putString(KEY_ROUTINE_MISSED_POLICY, p.routineMissedPolicy.name)
            .putString(KEY_ROUTINE_CONFLICT_POLICY, p.routineConflictPolicy.name)
            .putBoolean(KEY_AUTO_TOURS, p.autoToursEnabled)
            .putBoolean(KEY_AUTO_UPDATE_CHECK, p.autoUpdateCheckEnabled)
            .putLong(KEY_LAST_UPDATE_CHECK_MS, p.lastUpdateCheckMs)

        if (p.dismissedUpdateVersion != null) editor.putString(KEY_DISMISSED_UPDATE_VER, p.dismissedUpdateVersion)
        else editor.remove(KEY_DISMISSED_UPDATE_VER)

        if (p.lastParachuteRefillDayKey != null) editor.putString(KEY_PARACHUTE_REFILL_DAY, p.lastParachuteRefillDayKey)
        else editor.remove(KEY_PARACHUTE_REFILL_DAY)

        if (commitSync) editor.commit() else editor.apply()
    }

    private fun safeTheme(raw: String?): ThemeMode {
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    companion object {
        private const val PREFS_NAME = "focuslock_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_ANIMATIONS = "animations_enabled"
        private const val KEY_DEFAULT_DURATION = "default_duration_min"
        private const val KEY_DAILY_GOAL = "daily_goal_min"
        private const val KEY_QUALIFYING_MIN = "qualifying_min_per_day"
        private const val KEY_EXT_MINUTES = "extension_minutes"
        private const val KEY_EXT_LIMIT = "daily_extension_limit"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_FOCUS_GOAL = "focus_goal"
        private const val KEY_ALLOWED_PACKAGES = "allowed_packages_json"
        private const val KEY_BLOCKED_PACKAGES = "blocked_packages_json"
        private const val KEY_BLOCKING_MODE = "blocking_mode"
        private const val KEY_PARACHUTE_TOKENS = "parachute_tokens"
        private const val KEY_MAX_PARACHUTE_TOKENS = "max_parachute_tokens"
        private const val KEY_PARACHUTE_REFILL_DAY = "parachute_refill_day"
        private const val KEY_USAGE_FALLBACK = "usage_fallback_enabled"
        private const val KEY_STRICT_MODE = "strict_mode_enabled"
        private const val KEY_BLOCK_SETTINGS_STRICT = "block_settings_in_strict_mode"
        private const val KEY_POWER_MENU_GUARD = "power_menu_guard_in_strict_mode"
        private const val KEY_SHADE_GUARD = "notification_shade_guard_in_strict_mode"
        private const val KEY_TAMPER_LOCK_SCREEN = "lock_screen_on_tamper_in_strict_mode"
        private const val KEY_STEALTH_NO_FGS = "stealth_mode_no_fgs"
        private const val KEY_EXIT_COOLDOWN_SEC = "exit_cooldown_sec"
        private const val KEY_ROUTINE_MISSED_POLICY = "routine_missed_policy"
        private const val KEY_ROUTINE_CONFLICT_POLICY = "routine_conflict_policy"
        private const val KEY_ACTIVE_SESSION_ID = "active_session_id"
        private const val KEY_AUTO_TOURS = "auto_tours_enabled"
        private const val KEY_AUTO_UPDATE_CHECK = "auto_update_check_enabled"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_ms"
        private const val KEY_DISMISSED_UPDATE_VER = "dismissed_update_ver"
    }
}
