package com.shawon.focuslock.data.local.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.shawon.focuslock.core.common.AppJson
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.Routine
import com.shawon.focuslock.domain.model.SessionExitReason
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus

class FocusLockDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION,
) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_SESSIONS (
                id TEXT PRIMARY KEY NOT NULL,
                start_wall_ms INTEGER NOT NULL,
                start_elapsed_ms INTEGER NOT NULL,
                planned_duration_ms INTEGER NOT NULL,
                planned_end_wall_ms INTEGER NOT NULL,
                actual_elapsed_ms INTEGER NOT NULL,
                completed_wall_ms INTEGER,
                status TEXT NOT NULL,
                exit_reason TEXT NOT NULL,
                extension_count INTEGER NOT NULL,
                used_parachute INTEGER NOT NULL,
                allowed_packages_json TEXT NOT NULL,
                routine_id TEXT,
                day_key TEXT NOT NULL,
                boot_count INTEGER NOT NULL,
                blocking_mode TEXT NOT NULL DEFAULT 'ALLOWLIST',
                blocked_attempts INTEGER NOT NULL DEFAULT 0,
                intention TEXT,
                strict_locked INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_sessions_day_key ON $TABLE_SESSIONS(day_key)")
        db.execSQL("CREATE INDEX idx_sessions_status ON $TABLE_SESSIONS(status)")

        db.execSQL(
            """
            CREATE TABLE $TABLE_ROUTINES (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                start_hour INTEGER NOT NULL,
                start_minute INTEGER NOT NULL,
                duration_minutes INTEGER NOT NULL,
                repeat_days_json TEXT NOT NULL,
                enabled INTEGER NOT NULL,
                allowed_packages_json TEXT NOT NULL,
                last_triggered_day_key TEXT,
                created_at_ms INTEGER NOT NULL,
                locked_until_wall_ms INTEGER,
                blocking_mode TEXT NOT NULL DEFAULT 'ALLOWLIST'
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_ROUTINES ADD COLUMN locked_until_wall_ms INTEGER")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE $TABLE_SESSIONS ADD COLUMN blocking_mode TEXT NOT NULL DEFAULT 'ALLOWLIST'")
            db.execSQL("ALTER TABLE $TABLE_ROUTINES ADD COLUMN blocking_mode TEXT NOT NULL DEFAULT 'ALLOWLIST'")
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE $TABLE_SESSIONS ADD COLUMN blocked_attempts INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE $TABLE_SESSIONS ADD COLUMN intention TEXT")
            db.execSQL("ALTER TABLE $TABLE_SESSIONS ADD COLUMN strict_locked INTEGER NOT NULL DEFAULT 0")
        }
    }

    fun upsertSession(session: SessionRecord) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertWithOnConflict(TABLE_SESSIONS, null, session.toContentValues(), SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getSessionById(id: String): SessionRecord? {
        return readableDatabase.query(TABLE_SESSIONS, null, "id = ?", arrayOf(id), null, null, null, "1")
            .use { cursor -> if (cursor.moveToFirst()) cursor.toSessionRecord() else null }
    }

    fun getActiveOrRecoverySession(): SessionRecord? {
        val selection = "status IN (?, ?, ?)"
        val args = arrayOf(SessionStatus.PREPARING.name, SessionStatus.ACTIVE.name, SessionStatus.RECOVERY_REQUIRED.name)
        return readableDatabase.query(TABLE_SESSIONS, null, selection, args, null, null, "start_wall_ms DESC", "1")
            .use { cursor -> if (cursor.moveToFirst()) cursor.toSessionRecord() else null }
    }

    fun getAllSessions(): List<SessionRecord> {
        val result = ArrayList<SessionRecord>()
        readableDatabase.query(TABLE_SESSIONS, null, null, null, null, null, "start_wall_ms DESC").use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.toSessionRecord())
        }
        return result
    }

    fun getExtensionsUsedOnDay(dayKey: String): Int {
        val sql = "SELECT COALESCE(SUM(extension_count), 0) FROM $TABLE_SESSIONS WHERE day_key = ?"
        return readableDatabase.rawQuery(sql, arrayOf(dayKey)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun clearAllSessions() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_SESSIONS, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertRoutine(routine: Routine) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertWithOnConflict(TABLE_ROUTINES, null, routine.toContentValues(), SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteRoutine(id: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_ROUTINES, "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllRoutines(): List<Routine> {
        val result = ArrayList<Routine>()
        readableDatabase.query(
            TABLE_ROUTINES,
            null,
            null,
            null,
            null,
            null,
            "start_hour ASC, start_minute ASC, created_at_ms ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.toRoutine())
        }
        return result
    }

    fun clearAllRoutines() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_ROUTINES, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun SessionRecord.toContentValues(): ContentValues = ContentValues().apply {
        put("id", id)
        put("start_wall_ms", startWallMs)
        put("start_elapsed_ms", startElapsedMs)
        put("planned_duration_ms", plannedDurationMs)
        put("planned_end_wall_ms", plannedEndWallMs)
        put("actual_elapsed_ms", actualElapsedMs)
        if (completedWallMs != null) put("completed_wall_ms", completedWallMs) else putNull("completed_wall_ms")
        put("status", status.name)
        put("exit_reason", exitReason.name)
        put("extension_count", extensionCount)
        put("used_parachute", if (usedParachute) 1 else 0)
        put("allowed_packages_json", AppJson.encodeStringSet(allowedPackages))
        if (routineId != null) put("routine_id", routineId) else putNull("routine_id")
        put("day_key", dayKey)
        put("boot_count", bootCount)
        put("blocking_mode", blockingMode.name)
        put("blocked_attempts", blockedAttempts.coerceAtLeast(0))
        if (!intention.isNullOrBlank()) put("intention", intention) else putNull("intention")
        put("strict_locked", if (strictLocked) 1 else 0)
    }

    private fun Cursor.toSessionRecord(): SessionRecord {
        val completedIdx = getColumnIndexOrThrow("completed_wall_ms")
        val routineIdx = getColumnIndexOrThrow("routine_id")
        val modeIdx = getColumnIndex("blocking_mode")
        val blockedIdx = getColumnIndex("blocked_attempts")
        val intentionIdx = getColumnIndex("intention")
        val strictIdx = getColumnIndex("strict_locked")
        return SessionRecord(
            id = getString(getColumnIndexOrThrow("id")),
            startWallMs = getLong(getColumnIndexOrThrow("start_wall_ms")),
            startElapsedMs = getLong(getColumnIndexOrThrow("start_elapsed_ms")),
            plannedDurationMs = getLong(getColumnIndexOrThrow("planned_duration_ms")),
            plannedEndWallMs = getLong(getColumnIndexOrThrow("planned_end_wall_ms")),
            actualElapsedMs = getLong(getColumnIndexOrThrow("actual_elapsed_ms")),
            completedWallMs = if (isNull(completedIdx)) null else getLong(completedIdx),
            status = SessionStatus.safeValueOf(getString(getColumnIndexOrThrow("status"))),
            exitReason = SessionExitReason.safeValueOf(getString(getColumnIndexOrThrow("exit_reason"))),
            extensionCount = getInt(getColumnIndexOrThrow("extension_count")),
            usedParachute = getInt(getColumnIndexOrThrow("used_parachute")) != 0,
            allowedPackages = AppJson.decodeStringSet(getString(getColumnIndexOrThrow("allowed_packages_json"))),
            routineId = if (isNull(routineIdx)) null else getString(routineIdx),
            dayKey = getString(getColumnIndexOrThrow("day_key")),
            bootCount = getInt(getColumnIndexOrThrow("boot_count")),
            blockingMode = if (modeIdx == -1 || isNull(modeIdx)) BlockingMode.ALLOWLIST else BlockingMode.safeValueOf(getString(modeIdx)),
            blockedAttempts = if (blockedIdx == -1 || isNull(blockedIdx)) 0 else getInt(blockedIdx).coerceAtLeast(0),
            intention = if (intentionIdx == -1 || isNull(intentionIdx)) null else getString(intentionIdx),
            strictLocked = strictIdx != -1 && !isNull(strictIdx) && getInt(strictIdx) != 0,
        )
    }

    private fun Routine.toContentValues(): ContentValues = ContentValues().apply {
        put("id", id)
        put("name", name)
        put("start_hour", startHour)
        put("start_minute", startMinute)
        put("duration_minutes", durationMinutes)
        put("repeat_days_json", AppJson.encodeIntSet(repeatDays))
        put("enabled", if (enabled) 1 else 0)
        put("allowed_packages_json", AppJson.encodeStringSet(allowedPackages))
        if (lastTriggeredDayKey != null) put("last_triggered_day_key", lastTriggeredDayKey) else putNull("last_triggered_day_key")
        put("created_at_ms", createdAtMs)
        if (lockedUntilWallMs != null) put("locked_until_wall_ms", lockedUntilWallMs) else putNull("locked_until_wall_ms")
        put("blocking_mode", blockingMode.name)
    }

    private fun Cursor.toRoutine(): Routine {
        val triggeredIdx = getColumnIndexOrThrow("last_triggered_day_key")
        val lockIdx = getColumnIndex("locked_until_wall_ms")
        val modeIdx = getColumnIndex("blocking_mode")
        return Routine(
            id = getString(getColumnIndexOrThrow("id")),
            name = getString(getColumnIndexOrThrow("name")),
            startHour = getInt(getColumnIndexOrThrow("start_hour")),
            startMinute = getInt(getColumnIndexOrThrow("start_minute")),
            durationMinutes = getInt(getColumnIndexOrThrow("duration_minutes")),
            repeatDays = AppJson.decodeIntSet(getString(getColumnIndexOrThrow("repeat_days_json"))),
            enabled = getInt(getColumnIndexOrThrow("enabled")) != 0,
            allowedPackages = AppJson.decodeStringSet(getString(getColumnIndexOrThrow("allowed_packages_json"))),
            lastTriggeredDayKey = if (isNull(triggeredIdx)) null else getString(triggeredIdx),
            createdAtMs = getLong(getColumnIndexOrThrow("created_at_ms")),
            lockedUntilWallMs = if (lockIdx == -1 || isNull(lockIdx)) null else getLong(lockIdx),
            blockingMode = if (modeIdx == -1 || isNull(modeIdx)) BlockingMode.ALLOWLIST else BlockingMode.safeValueOf(getString(modeIdx)),
        )
    }

    companion object {
        private const val DB_NAME = "focuslock.db"
        private const val DB_VERSION = 5
        private const val TABLE_SESSIONS = "sessions"
        private const val TABLE_ROUTINES = "routines"
    }
}
