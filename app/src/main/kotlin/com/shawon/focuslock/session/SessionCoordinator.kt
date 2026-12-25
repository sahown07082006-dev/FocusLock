package com.shawon.focuslock.session

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import com.shawon.focuslock.blocking.BlockingController
import com.shawon.focuslock.blocking.FocusAccessibilityService
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.core.time.SessionClock
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.data.local.datastore.PreferencesStore
import com.shawon.focuslock.data.repository.SessionRepository
import com.shawon.focuslock.domain.model.ActiveSessionSnapshot
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.domain.model.SessionExitReason
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus
import com.shawon.focuslock.widgets.FocusWidgetProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.coroutines.coroutineContext

sealed class SessionResult {
    data class Success(val record: SessionRecord) : SessionResult()
    data class Error(val message: String) : SessionResult()
}

class SessionCoordinator(
    private val context: Context,
    private val clock: SessionClock,
    private val sessionRepository: SessionRepository,
    private val preferencesStore: PreferencesStore,
    private val readBootCount: () -> Int,
    private val onProtectionRefresh: () -> Unit,
    private val blockingControllerProvider: () -> BlockingController,
    private val onSessionEndedHook: () -> Unit = {},
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    private val serviceBridge = SessionServiceBridge(context)
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val initialRecoveryDone = CompletableDeferred<Unit>()
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(ActiveSessionSnapshot())
    val state: StateFlow<ActiveSessionSnapshot> = _state.asStateFlow()

    @Volatile
    private var lastNotificationMinute: Long = -1L

    @Volatile
    private var lastPersistedMinute: Long = -1L

    fun hasUiCollector(): Boolean = _state.subscriptionCount.value > 0

    fun isSessionActive(): Boolean {
        val rec = _state.value.record ?: return false
        return rec.status == SessionStatus.ACTIVE || rec.status == SessionStatus.PREPARING
    }

    /**
     * Computes live remaining time directly from the clock so overlay/block screen
     * never reads a stale sleeping ticker value.
     */
    fun currentRemainingMillis(): Long {
        val rec = _state.value.record ?: return 0L
        if (rec.status.isTerminal) return 0L
        val elapsed = computeElapsedMillis(rec).coerceAtLeast(0L)
        val remaining = (rec.plannedDurationMs - elapsed).coerceAtLeast(0L)
        if (remaining == 0L && rec.status == SessionStatus.ACTIVE) {
            syncOnResume()
        }
        return remaining
    }

    suspend fun awaitInitialRecovery() {
        initialRecoveryDone.await()
    }

    fun syncOnResume() {
        scope.launch {
            awaitInitialRecovery()
            val hasRecord = _state.value.record != null ||
                withContext(Dispatchers.IO) { sessionRepository.getActiveOrRecoverySession() != null }
            if (hasRecord) {
                val finished = checkExpiryNow()
                if (!finished && _state.value.isRunning) {
                    // Wake sleeping 5m background ticker immediately when UI becomes visible.
                    startTicker()
                }
            }
        }
    }

    suspend fun checkExpiryNow(): Boolean = mutex.withLock {
        val current = _state.value.record ?: withContext(Dispatchers.IO) {
            sessionRepository.getActiveOrRecoverySession()
        } ?: return@withLock false

        if (current.status.isTerminal) return@withLock false

        val elapsed = computeElapsedMillis(current).coerceAtLeast(0L)
        val remaining = (current.plannedDurationMs - elapsed).coerceAtLeast(0L)
        if (remaining == 0L) {
            finalizeLocked(
                record = current,
                targetStatus = SessionStatus.COMPLETED,
                exitReason = SessionExitReason.COMPLETED,
                usedParachute = current.usedParachute,
                actualElapsedMs = current.plannedDurationMs,
            )
            return@withLock true
        }

        _state.value = _state.value.copy(
            record = current,
            elapsedMillis = elapsed,
            remainingMillis = remaining,
            progress = progressFor(elapsed, current.plannedDurationMs),
            isRunning = current.status == SessionStatus.ACTIVE,
        )
        return@withLock false
    }

    fun recoverIfNeeded() {
        scope.launch {
            recoverNow()
        }
    }

    suspend fun recoverNow() {
        try {
            mutex.withLock {
                val existing = withContext(Dispatchers.IO) { sessionRepository.getActiveOrRecoverySession() }
                if (existing == null) {
                    SessionWatchdog.cancel(context)
                    val extToday = withContext(Dispatchers.IO) {
                        sessionRepository.getExtensionsUsedOnDay(TimeUtils.todayDayKey())
                    }
                    _state.value = ActiveSessionSnapshot(extensionsUsedToday = extToday)
                    onProtectionRefresh()
                    return@withLock
                }

                val nowWall = clock.wallTimeMillis()
                val nowElapsed = clock.elapsedRealtimeMillis()
                val currentBoot = readBootCount()
                val rebooted = existing.bootCount != -1 && currentBoot != -1 && existing.bootCount != currentBoot
                val autoTimeOn = isAutoTimeEnabled()
                val clockWentBackward = autoTimeOn && nowWall < existing.startWallMs - CLOCK_DRIFT_TOLERANCE_MS

                val elapsed = when {
                    rebooted && autoTimeOn ->
                        (nowWall - existing.startWallMs).coerceIn(existing.actualElapsedMs, existing.plannedDurationMs)
                    rebooted && !autoTimeOn ->
                        // Manual clock mode: never trust wall clock after reboot; use saved elapsed + uptime since boot.
                        (existing.actualElapsedMs + nowElapsed).coerceIn(existing.actualElapsedMs, existing.plannedDurationMs)
                    else -> computeElapsedMillis(existing)
                }
                val remaining = (existing.plannedDurationMs - elapsed).coerceAtLeast(0L)

                if (remaining == 0L) {
                    finalizeLocked(
                        record = existing,
                        targetStatus = SessionStatus.COMPLETED,
                        exitReason = SessionExitReason.COMPLETED,
                        usedParachute = existing.usedParachute,
                        actualElapsedMs = existing.plannedDurationMs,
                    )
                    return@withLock
                }

                val prefs = preferencesStore.current()
                val ss = AppStringsProvider.get(context, prefs.language).session
                val exitReport = withContext(Dispatchers.IO) {
                    ProcessExitMonitor.findLatestExitSince(context, existing.startWallMs, prefs.language)
                }

                if (clockWentBackward && !prefs.strictModeEnabled) {
                    val flagged = existing.copy(
                        status = SessionStatus.RECOVERY_REQUIRED,
                        actualElapsedMs = elapsed.coerceAtLeast(0L),
                    )
                    val extToday = withContext(Dispatchers.IO) {
                        sessionRepository.saveSession(flagged)
                        sessionRepository.getExtensionsUsedOnDay(TimeUtils.todayDayKey())
                    }
                    _state.value = ActiveSessionSnapshot(
                        record = flagged,
                        remainingMillis = remaining,
                        elapsedMillis = elapsed,
                        progress = progressFor(elapsed, flagged.plannedDurationMs),
                        extensionsUsedToday = extToday,
                        isRunning = false,
                        needsRecovery = true,
                        interruptionNotice = ss.recoveryClockChanged,
                    )
                    onProtectionRefresh()
                } else {
                    val resumed = existing.copy(
                        status = SessionStatus.ACTIVE,
                        startElapsedMs = if (rebooted) nowElapsed - elapsed else existing.startElapsedMs,
                        plannedEndWallMs = nowWall + remaining,
                        actualElapsedMs = elapsed,
                        bootCount = currentBoot,
                    )
                    withContext(Dispatchers.IO) { sessionRepository.saveSession(resumed) }
                    val notice = when {
                        rebooted -> ss.recoveryRebooted
                        else -> exitReport?.label
                    }
                    val startError = syncService(remaining)
                    activateRuntimeLocked(resumed, elapsed, remaining, startError, notice)
                }
            }
        } finally {
            initialRecoveryDone.complete(Unit)
        }
    }

    suspend fun startSession(
        durationMinutes: Int,
        allowedPackagesOverride: Set<String>? = null,
        routineId: String? = null,
        blockingModeOverride: BlockingMode? = null,
        intention: String? = null,
        strictLockedOverride: Boolean = false,
    ): SessionResult {
        awaitInitialRecovery()
        return mutex.withLock {
            val current = _state.value.record ?: withContext(Dispatchers.IO) {
                sessionRepository.getActiveOrRecoverySession()
            }
            if (current != null && !current.status.isTerminal) {
                return@withLock SessionResult.Error("A focus session is already in progress.")
            }
            val validMinutes = durationMinutes.coerceIn(MIN_DURATION_MINUTES, MAX_DURATION_MINUTES)
            val durationMs = validMinutes * 60_000L
            val nowWall = clock.wallTimeMillis()
            val nowElapsed = clock.elapsedRealtimeMillis()
            val prefs = preferencesStore.current()
            val snapshotMode = blockingModeOverride ?: prefs.blockingMode
            val defaultSet = if (snapshotMode == BlockingMode.BLOCKLIST) prefs.blockedPackages else prefs.allowedPackages
            val snapshotAllowed = (allowedPackagesOverride ?: defaultSet).toSet()

            val active = withContext(Dispatchers.IO) {
                val preparing = SessionRecord(
                    id = UUID.randomUUID().toString(),
                    startWallMs = nowWall,
                    startElapsedMs = nowElapsed,
                    plannedDurationMs = durationMs,
                    plannedEndWallMs = nowWall + durationMs,
                    actualElapsedMs = 0L,
                    status = SessionStatus.PREPARING,
                    exitReason = SessionExitReason.NONE,
                    extensionCount = 0,
                    usedParachute = false,
                    allowedPackages = snapshotAllowed,
                    routineId = routineId,
                    dayKey = TimeUtils.dayKeyFromMillis(nowWall),
                    bootCount = readBootCount(),
                    blockingMode = snapshotMode,
                    intention = intention?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                    strictLocked = strictLockedOverride || prefs.strictModeEnabled,
                )
                sessionRepository.saveSession(preparing)
                preparing.copy(status = SessionStatus.ACTIVE).also { sessionRepository.saveSession(it) }
            }

            val startError = syncService(durationMs)
            activateRuntimeLocked(active, elapsed = 0L, remaining = durationMs, startError = startError)
            SessionResult.Success(active)
        }
    }

    suspend fun resumeRecoveredSession(): SessionResult = mutex.withLock {
        val record = _state.value.record ?: return@withLock SessionResult.Error("No session to recover.")
        if (record.status != SessionStatus.RECOVERY_REQUIRED) {
            return@withLock SessionResult.Error("Session does not need recovery.")
        }
        val nowElapsed = clock.elapsedRealtimeMillis()
        val alreadyElapsed = computeElapsedMillis(record).coerceIn(0L, record.plannedDurationMs)
        val remaining = (record.plannedDurationMs - alreadyElapsed).coerceAtLeast(0L)
        if (remaining == 0L) {
            val done = finalizeLocked(
                record = record,
                targetStatus = SessionStatus.COMPLETED,
                exitReason = SessionExitReason.COMPLETED,
                usedParachute = record.usedParachute,
                actualElapsedMs = record.plannedDurationMs,
            )
            return@withLock SessionResult.Success(done)
        }

        val resumed = withContext(Dispatchers.IO) {
            record.copy(
                status = SessionStatus.ACTIVE,
                startElapsedMs = nowElapsed - alreadyElapsed,
                plannedEndWallMs = clock.wallTimeMillis() + remaining,
                actualElapsedMs = alreadyElapsed,
                bootCount = readBootCount(),
            ).also { sessionRepository.saveSession(it) }
        }
        val startError = syncService(remaining)
        activateRuntimeLocked(resumed, alreadyElapsed, remaining, startError)
        SessionResult.Success(resumed)
    }

    suspend fun dismissRecoveredSession(): SessionResult = mutex.withLock {
        val record = _state.value.record ?: return@withLock SessionResult.Error("No session to dismiss.")
        val elapsed = computeElapsedMillis(record).coerceIn(0L, record.plannedDurationMs)
        val ended = finalizeLocked(
            record = record,
            targetStatus = SessionStatus.INTERRUPTED,
            exitReason = SessionExitReason.SYSTEM_INTERRUPTION,
            usedParachute = record.usedParachute,
            actualElapsedMs = elapsed,
        )
        SessionResult.Success(ended)
    }

    suspend fun extendActiveSession(): SessionResult = mutex.withLock {
        val record = _state.value.record ?: return@withLock SessionResult.Error("No active session.")
        if (record.status != SessionStatus.ACTIVE) {
            return@withLock SessionResult.Error("Only active sessions can be extended.")
        }
        val prefs = preferencesStore.current()
        val usedToday = withContext(Dispatchers.IO) {
            sessionRepository.getExtensionsUsedOnDay(TimeUtils.todayDayKey())
        }
        if (usedToday >= prefs.dailyExtensionLimit) {
            return@withLock SessionResult.Error("Daily extension limit reached.")
        }

        val extraMs = prefs.extensionMinutes.coerceIn(1, 60) * 60_000L
        val elapsed = computeElapsedMillis(record).coerceAtLeast(0L)
        val updated = withContext(Dispatchers.IO) {
            record.copy(
                plannedDurationMs = record.plannedDurationMs + extraMs,
                plannedEndWallMs = record.plannedEndWallMs + extraMs,
                actualElapsedMs = elapsed,
                extensionCount = record.extensionCount + 1,
            ).also { sessionRepository.saveSession(it) }
        }

        val remaining = (updated.plannedDurationMs - elapsed).coerceAtLeast(0L)
        _state.value = _state.value.copy(
            record = updated,
            elapsedMillis = elapsed,
            remainingMillis = remaining,
            progress = progressFor(elapsed, updated.plannedDurationMs),
            extensionsUsedToday = usedToday + 1,
        )
        serviceBridge.updateNotification(remaining)
        SessionWatchdog.scheduleSessionAlarms(context, updated.plannedEndWallMs)
        SessionResult.Success(updated)
    }

    suspend fun exitWithParachute(): SessionResult = mutex.withLock {
        val record = _state.value.record ?: return@withLock SessionResult.Error("No active session.")
        if (record.status.isTerminal) {
            return@withLock SessionResult.Error("Session has already ended.")
        }
        if (preferencesStore.current().strictModeEnabled || record.strictLocked) {
            return@withLock SessionResult.Error("Strict Mode is active for this session.")
        }
        val consumed = withContext(Dispatchers.IO) { preferencesStore.consumeParachuteToken() }
        if (!consumed) {
            return@withLock SessionResult.Error("No Parachute tokens remaining today.")
        }
        val elapsed = computeElapsedMillis(record).coerceIn(0L, record.plannedDurationMs)
        val ended = finalizeLocked(
            record = record,
            targetStatus = SessionStatus.CANCELLED,
            exitReason = SessionExitReason.PARACHUTE,
            usedParachute = true,
            actualElapsedMs = elapsed,
        )
        SessionResult.Success(ended)
    }

    suspend fun lockStrictModeNow(): SessionResult = mutex.withLock {
        val record = _state.value.record ?: return@withLock SessionResult.Error("No active session.")
        if (record.status != SessionStatus.ACTIVE) {
            return@withLock SessionResult.Error("Only active sessions can be locked.")
        }
        val updated = withContext(Dispatchers.IO) {
            record.copy(strictLocked = true).also { sessionRepository.saveSession(it) }
        }
        _state.value = _state.value.copy(record = updated)
        onProtectionRefresh()
        SessionResult.Success(updated)
    }

    fun syncServiceMode() {
        val current = _state.value
        if (current.isRunning && current.record != null) {
            syncService(currentRemainingMillis())
            onProtectionRefresh()
        }
    }

    fun clearLastCompletedSummary() {
        _state.value = _state.value.copy(
            lastCompletedRecord = null,
            startError = null,
            interruptionNotice = null,
        )
    }

    private suspend fun activateRuntimeLocked(
        active: SessionRecord,
        elapsed: Long,
        remaining: Long,
        startError: String? = null,
        interruptionNotice: String? = null,
    ) {
        blockingControllerProvider().activate(active.blockedAttempts)
        SessionWatchdog.dismissWarningNotification(context)
        SessionWatchdog.scheduleSessionAlarms(context, active.plannedEndWallMs)
        val extToday = withContext(Dispatchers.IO) {
            sessionRepository.getExtensionsUsedOnDay(TimeUtils.todayDayKey())
        }
        _state.value = ActiveSessionSnapshot(
            record = active,
            remainingMillis = remaining,
            elapsedMillis = elapsed,
            progress = progressFor(elapsed, active.plannedDurationMs),
            extensionsUsedToday = extToday,
            isRunning = true,
            needsRecovery = false,
            lastCompletedRecord = null,
            startError = startError,
            interruptionNotice = interruptionNotice,
        )
        lastNotificationMinute = -1L
        lastPersistedMinute = elapsed / 300_000L
        onProtectionRefresh()
        FocusWidgetProvider.requestRefresh(context)
        startTicker()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                var remainingSnapshot = 0L
                val finished = mutex.withLock {
                    val rec = _state.value.record ?: return@withLock true
                    if (rec.status != SessionStatus.ACTIVE) return@withLock true

                    val elapsed = computeElapsedMillis(rec).coerceAtLeast(0L)
                    val remaining = (rec.plannedDurationMs - elapsed).coerceAtLeast(0L)
                    remainingSnapshot = remaining
                    if (remaining == 0L) {
                        finalizeLocked(
                            record = rec,
                            targetStatus = SessionStatus.COMPLETED,
                            exitReason = SessionExitReason.COMPLETED,
                            usedParachute = rec.usedParachute,
                            actualElapsedMs = rec.plannedDurationMs,
                        )
                        true
                    } else {
                        val elapsedBucket = elapsed / 300_000L
                        val updatedRecord = if (elapsedBucket != lastPersistedMinute) {
                            lastPersistedMinute = elapsedBucket
                            withContext(Dispatchers.IO) {
                                rec.copy(actualElapsedMs = elapsed, blockedAttempts = maxOf(rec.blockedAttempts, blockingControllerProvider().state.value.blockedAttemptCount)).also { sessionRepository.saveSession(it) }
                            }
                        } else {
                            rec
                        }

                        val interactive = powerManager?.isInteractive ?: true
                        _state.value = _state.value.copy(
                            record = updatedRecord,
                            elapsedMillis = elapsed,
                            remainingMillis = remaining,
                            progress = progressFor(elapsed, updatedRecord.plannedDurationMs),
                            isRunning = true,
                        )
                        val minuteBucket = remaining / 60_000L
                        if (interactive && minuteBucket != lastNotificationMinute) {
                            lastNotificationMinute = minuteBucket
                            serviceBridge.updateNotification(remaining)
                        }
                        false
                    }
                }
                if (finished) break

                val interactive = powerManager?.isInteractive ?: true
                val uiVisible = hasUiCollector()
                val stepDelayMs = when {
                    remainingSnapshot <= 5_000L -> remainingSnapshot.coerceIn(250L, 1_000L)
                    interactive && uiVisible -> 1_000L
                    interactive -> 15_000L
                    else -> minOf(remainingSnapshot, 300_000L)
                }
                delay(stepDelayMs)
            }
        }
    }

    private suspend fun finalizeLocked(
        record: SessionRecord,
        targetStatus: SessionStatus,
        exitReason: SessionExitReason,
        usedParachute: Boolean,
        actualElapsedMs: Long,
    ): SessionRecord {
        if (record.status.isTerminal) return record

        val existingTicker = tickerJob
        tickerJob = null
        val currentJob = coroutineContext[Job]
        if (existingTicker != null && existingTicker !== currentJob) {
            existingTicker.cancel()
        }

        return withContext(NonCancellable) {
            val totalBlocked = maxOf(record.blockedAttempts, blockingControllerProvider().state.value.blockedAttemptCount)
            val finalRecord = record.copy(
                status = targetStatus,
                exitReason = exitReason,
                usedParachute = usedParachute,
                actualElapsedMs = actualElapsedMs.coerceIn(0L, record.plannedDurationMs),
                completedWallMs = clock.wallTimeMillis(),
                blockedAttempts = totalBlocked,
            )
            val extToday = withContext(Dispatchers.IO) {
                sessionRepository.saveSession(finalRecord)
                sessionRepository.getExtensionsUsedOnDay(TimeUtils.todayDayKey())
            }
            blockingControllerProvider().deactivate()
            SessionWatchdog.cancel(context)
            serviceBridge.stop()
            onSessionEndedHook()
            if (targetStatus == SessionStatus.COMPLETED && preferencesStore.current().soundEnabled) {
                SessionFeedback.playCompletionChime(context)
            }
            if (targetStatus == SessionStatus.COMPLETED) {
                PomodoroManager.onFocusCycleCompleted(context)
            } else if (targetStatus == SessionStatus.CANCELLED) {
                PomodoroManager.cancel(context)
            }

            _state.value = ActiveSessionSnapshot(
                record = null,
                extensionsUsedToday = extToday,
                isRunning = false,
                needsRecovery = false,
                lastCompletedRecord = finalRecord,
            )
            onProtectionRefresh()
            FocusWidgetProvider.requestRefresh(context)
            finalRecord
        }
    }

    private fun computeElapsedMillis(record: SessionRecord): Long {
        val currentBoot = readBootCount()
        val sameBoot = record.bootCount != -1 && currentBoot != -1 && record.bootCount == currentBoot
        return if (sameBoot) {
            (clock.elapsedRealtimeMillis() - record.startElapsedMs).coerceAtLeast(0L)
        } else if (isAutoTimeEnabled()) {
            (clock.wallTimeMillis() - record.startWallMs).coerceAtLeast(0L)
        } else {
            (record.actualElapsedMs + clock.elapsedRealtimeMillis()).coerceAtLeast(record.actualElapsedMs)
        }
    }

    private fun isAutoTimeEnabled(): Boolean {
        return try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME, 1) == 1
        } catch (_: Exception) {
            true
        }
    }

    private fun progressFor(elapsed: Long, planned: Long): Float {
        if (planned <= 0L) return 0f
        return (elapsed.toFloat() / planned.toFloat()).coerceIn(0f, 1f)
    }

    private fun syncService(remainingMillis: Long): String? {
        return serviceBridge.syncForActiveSession(
            remainingMillis = remainingMillis,
            stealthModeNoFgs = preferencesStore.current().stealthModeNoFgs,
            accessibilityLive = FocusAccessibilityService.isConnected.value,
        )
    }

    companion object {
        const val MIN_DURATION_MINUTES = 1
        const val MAX_DURATION_MINUTES = 4320
        private const val CLOCK_DRIFT_TOLERANCE_MS = 60_000L
    }
}
