package com.shawon.focuslock.data.repository

import com.shawon.focuslock.data.local.database.FocusLockDatabase
import com.shawon.focuslock.data.local.datastore.PreferencesStore
import com.shawon.focuslock.domain.model.Routine
import com.shawon.focuslock.domain.model.SessionRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionRepository(
    private val database: FocusLockDatabase,
    private val preferencesStore: PreferencesStore,
) {
    private val lock = Any()
    private val _history = MutableStateFlow<List<SessionRecord>>(emptyList())
    val history: StateFlow<List<SessionRecord>> = _history.asStateFlow()

    fun refreshHistory() {
        synchronized(lock) { _history.value = database.getAllSessions() }
    }

    fun saveSession(session: SessionRecord) {
        synchronized(lock) {
            val existingPointer = preferencesStore.getActiveSessionId()
            val isOngoingActiveUpdate = !session.status.isTerminal && existingPointer == session.id

            database.upsertSession(session)
            if (session.status.isTerminal) {
                if (existingPointer == session.id) {
                    preferencesStore.setActiveSessionId(null)
                }
            } else {
                preferencesStore.setActiveSessionId(session.id)
            }

            // Stats & Insights only consume terminal sessions; skip full-table reload during periodic ticks
            if (!isOngoingActiveUpdate) {
                _history.value = database.getAllSessions()
            }
        }
    }

    fun getSessionById(id: String): SessionRecord? = synchronized(lock) { database.getSessionById(id) }

    fun getActiveOrRecoverySession(): SessionRecord? = synchronized(lock) {
        val pointerId = preferencesStore.getActiveSessionId()
        val byPointer = pointerId?.let { database.getSessionById(it) }
        if (byPointer != null && !byPointer.status.isTerminal) byPointer else database.getActiveOrRecoverySession()
    }

    fun getExtensionsUsedOnDay(dayKey: String): Int = synchronized(lock) { database.getExtensionsUsedOnDay(dayKey) }

    fun clearAll() {
        synchronized(lock) {
            database.clearAllSessions()
            preferencesStore.setActiveSessionId(null)
            _history.value = emptyList()
        }
    }
}

class RoutineRepository(
    private val database: FocusLockDatabase,
) {
    private val lock = Any()
    private val _routines = MutableStateFlow<List<Routine>>(emptyList())
    val routines: StateFlow<List<Routine>> = _routines.asStateFlow()

    fun refresh() {
        synchronized(lock) { _routines.value = database.getAllRoutines() }
    }

    fun saveRoutine(routine: Routine) {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val existing = (_routines.value.firstOrNull { it.id == routine.id }
                ?: database.getAllRoutines().firstOrNull { it.id == routine.id })
            val toPersist = if (existing != null && existing.isLocked(now)) {
                val nextLock = maxOf(existing.lockedUntilWallMs ?: 0L, routine.lockedUntilWallMs ?: 0L)
                existing.copy(enabled = true, lockedUntilWallMs = nextLock)
            } else {
                if (routine.isLocked(now)) routine.copy(enabled = true) else routine
            }
            database.upsertRoutine(toPersist)
            _routines.value = database.getAllRoutines()
        }
    }

    fun toggleRoutine(id: String, enabled: Boolean): Boolean {
        return synchronized(lock) {
            val now = System.currentTimeMillis()
            val existing = _routines.value.firstOrNull { it.id == id }
                ?: database.getAllRoutines().firstOrNull { it.id == id }
                ?: return@synchronized false
            if (!enabled && existing.isLocked(now)) return@synchronized false
            database.upsertRoutine(existing.copy(enabled = enabled))
            _routines.value = database.getAllRoutines()
            true
        }
    }

    fun markTriggered(id: String, dayKey: String) {
        synchronized(lock) {
            val existing = _routines.value.firstOrNull { it.id == id }
                ?: database.getAllRoutines().firstOrNull { it.id == id }
                ?: return
            database.upsertRoutine(existing.copy(lastTriggeredDayKey = dayKey))
            _routines.value = database.getAllRoutines()
        }
    }

    fun deleteRoutine(id: String): Boolean {
        return synchronized(lock) {
            val now = System.currentTimeMillis()
            val existing = _routines.value.firstOrNull { it.id == id }
                ?: database.getAllRoutines().firstOrNull { it.id == id }
            if (existing != null && existing.isLocked(now)) return@synchronized false
            database.deleteRoutine(id)
            _routines.value = database.getAllRoutines()
            true
        }
    }

    fun clearAll() {
        synchronized(lock) {
            database.clearAllRoutines()
            _routines.value = emptyList()
        }
    }
}
