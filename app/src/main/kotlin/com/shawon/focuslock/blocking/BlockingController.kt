package com.shawon.focuslock.blocking

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.shawon.focuslock.MainActivity
import com.shawon.focuslock.core.i18n.AppStrings
import com.shawon.focuslock.core.i18n.StringsEn
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.domain.model.BlockingMode
import com.shawon.focuslock.features.session.BlockScreenActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DetectionSource {
    ACCESSIBILITY,
    USAGE_STATS_FALLBACK,
}

data class BlockingState(
    val active: Boolean = false,
    val lastEvaluatedPackage: String? = null,
    val lastDecision: BlockDecision = BlockDecision.ALLOW,
    val lastSource: DetectionSource? = null,
    val blockedAttemptCount: Int = 0,
)

class BlockingController(
    private val context: Context,
    private val systemPackagesResolver: SystemPackagesResolver,
    private val isSessionActive: () -> Boolean,
    private val currentAllowedPackages: () -> Set<String>,
    private val currentRemainingMillis: () -> Long,
    private val isProtectionAvailable: () -> Boolean,
    private val isSettingsBlockedInStrictMode: () -> Boolean = { false },
    private val currentBlockingMode: () -> BlockingMode = { BlockingMode.ALLOWLIST },
    private val stringsProvider: () -> AppStrings = { StringsEn },
    private val isDarkThemeProvider: () -> Boolean = { true },
    private val currentIntentionProvider: () -> String? = { null },
) {
    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Volatile
    private var cachedInCall: Boolean = false

    @Volatile
    private var lastCallCheckElapsedMs: Long = 0L

    @Volatile
    private var curtainActive: Boolean = false

    @Volatile
    private var homeEjectedForCurrentCurtain: Boolean = false

    private var onCancelPendingHome: (() -> Unit)? = null
    private var onFallbackGoHome: (() -> Unit)? = null
    private var pendingHomeScheduled: Boolean = false

    private val overlayManager = BlockOverlayManager(
        context = context,
        remainingMillisProvider = currentRemainingMillis,
        isCallActiveProvider = ::isPhoneInCallOrRinging,
        onReturnToApp = {
            clearCurtainStateLocked()
            launchMainApp()
        },
        onGoHome = {
            val needEject = synchronized(lock) {
                val eject = !homeEjectedForCurrentCurtain
                clearCurtainStateLocked()
                eject
            }
            if (needEject) {
                onFallbackGoHome?.invoke() ?: sendHomeIntentSafe()
            }
        },
        onOpenDialer = {
            clearCurtainStateLocked()
            openDialerSafe()
        },
        stringsProvider = stringsProvider,
        isDarkThemeProvider = isDarkThemeProvider,
        currentIntentionProvider = currentIntentionProvider,
    )

    private val _state = MutableStateFlow(BlockingState())
    val state: StateFlow<BlockingState> = _state.asStateFlow()

    private var lastRedirectPackage: String? = null
    private var lastRedirectAtMs: Long = 0L

    fun activate(initialBlockedAttempts: Int = 0) {
        systemPackagesResolver.refreshAsync()
        synchronized(lock) {
            clearCurtainStateLocked()
            _state.value = BlockingState(
                active = true,
                lastDecision = BlockDecision.ALLOW,
                blockedAttemptCount = initialBlockedAttempts.coerceAtLeast(0),
            )
        }
    }

    fun deactivate() {
        synchronized(lock) {
            clearCurtainStateLocked()
            _state.value = BlockingState(active = false, lastDecision = BlockDecision.ALLOW)
            lastRedirectPackage = null
            lastRedirectAtMs = 0L
        }
        overlayManager.dismissImmediate()
    }

    fun dismissOverlay() {
        synchronized(lock) { clearCurtainStateLocked() }
        overlayManager.dismiss()
    }

    fun dismissOverlayImmediate() {
        synchronized(lock) { clearCurtainStateLocked() }
        overlayManager.dismissImmediate()
    }

    fun isPhoneInCallOrRinging(): Boolean {
        val nowElapsed = SystemClock.elapsedRealtime()
        if (nowElapsed - lastCallCheckElapsedMs < CALL_STATE_CACHE_MS) {
            return cachedInCall
        }
        val mode = try {
            audioManager?.mode ?: AudioManager.MODE_NORMAL
        } catch (_: Exception) {
            AudioManager.MODE_NORMAL
        }
        val activeCall = mode == AudioManager.MODE_RINGTONE ||
            mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION
        cachedInCall = activeCall
        lastCallCheckElapsedMs = nowElapsed
        return activeCall
    }

    /**
     * Used strictly for Settings/Uninstall tamper protection (instant ejection + Activity redirect).
     */
    fun forceBlockRedirect(packageName: String?, source: DetectionSource) {
        if (!isSessionActive() || isPhoneInCallOrRinging()) {
            dismissOverlayImmediate()
            return
        }
        synchronized(lock) {
            clearCurtainStateLocked()
            val prev = _state.value
            val trigger = shouldRedirect(packageName)
            val nextAttempts = if (trigger) prev.blockedAttemptCount + 1 else prev.blockedAttemptCount
            _state.value = prev.copy(
                active = true,
                lastEvaluatedPackage = packageName,
                lastDecision = BlockDecision.BLOCK,
                lastSource = source,
                blockedAttemptCount = nextAttempts,
            )
            if (trigger) {
                val remaining = currentRemainingMillis()
                overlayManager.showOrUpdate(remaining, nextAttempts)
                launchBlockScreen(blockedPackage = packageName, remainingMillis = remaining)
            }
        }
    }

    fun onForegroundPackageDetected(
        packageName: String?,
        source: DetectionSource,
        onBeforeBlockRedirect: (() -> Unit)? = null,
        onScheduleHomeEject: (() -> Unit)? = null,
        onCancelHomeEject: (() -> Unit)? = null,
        onImmediateGoHome: (() -> Unit)? = null,
    ): BlockDecision {
        if (!isSessionActive() || isPhoneInCallOrRinging()) {
            onCancelHomeEject?.invoke()
            dismissOverlayImmediate()
            return if (isPhoneInCallOrRinging()) BlockDecision.EXEMPT else BlockDecision.ALLOW
        }

        val input = BlockEvaluationInput(
            sessionActive = true,
            foregroundPackage = packageName,
            ownPackageName = context.packageName,
            allowedPackages = currentAllowedPackages(),
            launcherPackages = systemPackagesResolver.launcherPackages(),
            emergencyPackages = systemPackagesResolver.emergencyPackages(),
            systemExemptPackages = systemPackagesResolver.systemExemptPackages(),
            protectionAvailable = isProtectionAvailable(),
            blockSettingsInStrictMode = isSettingsBlockedInStrictMode(),
            blockingMode = currentBlockingMode(),
        )

        val decision = BlockDecisionEngine.evaluate(input)
        val hasOverlayPerm = PermissionManager.isOverlayGranted(context)

        synchronized(lock) {
            if (onCancelHomeEject != null) onCancelPendingHome = onCancelHomeEject
            if (onImmediateGoHome != null) onFallbackGoHome = onImmediateGoHome

            val prev = _state.value
            val isNewBlock = decision == BlockDecision.BLOCK && shouldRedirect(packageName)
            val nextAttempts = if (isNewBlock) prev.blockedAttemptCount + 1 else prev.blockedAttemptCount
            _state.value = prev.copy(
                active = true,
                lastEvaluatedPackage = packageName,
                lastDecision = decision,
                lastSource = source,
                blockedAttemptCount = nextAttempts,
            )

            when (decision) {
                BlockDecision.BLOCK -> {
                    if (hasOverlayPerm) {
                        val remaining = currentRemainingMillis()
                        val alreadyCurtain = curtainActive && overlayManager.isVisible()
                        curtainActive = true
                        overlayManager.showOrUpdate(remaining, nextAttempts)

                        // Schedule silent background HOME once per curtain episode (stops background video/audio)
                        if (!alreadyCurtain && !homeEjectedForCurrentCurtain && !pendingHomeScheduled) {
                            if (onScheduleHomeEject != null) {
                                pendingHomeScheduled = true
                                onScheduleHomeEject.invoke()
                            } else {
                                homeEjectedForCurrentCurtain = true
                                onBeforeBlockRedirect?.invoke()
                            }
                        }
                    } else if (isNewBlock) {
                        // Fallback when Overlay permission is NOT granted: clean single Activity redirect
                        onBeforeBlockRedirect?.invoke()
                        launchBlockScreen(blockedPackage = packageName, remainingMillis = currentRemainingMillis())
                    }
                }
                BlockDecision.ALLOW -> {
                    // User opened an allowed Essential app: always clear curtain smoothly
                    clearCurtainStateLocked()
                    overlayManager.dismiss()
                }
                BlockDecision.EXEMPT -> {
                    val pkg = packageName?.trim().orEmpty()
                    val isOwnOrEmergency = pkg == context.packageName || pkg in input.emergencyPackages
                    if (isOwnOrEmergency) {
                        clearCurtainStateLocked()
                        overlayManager.dismissImmediate()
                    } else if (!curtainActive) {
                        overlayManager.dismiss()
                    }
                    // If curtainActive == true and pkg is Launcher/SystemUI (from silent background HOME),
                    // Option A keeps the calm curtain visible until the user taps "Home screen" or "Return to FocusLock".
                }
                BlockDecision.UNKNOWN,
                BlockDecision.PROTECTION_UNAVAILABLE,
                -> Unit
            }
        }
        return decision
    }

    fun markCurtainHomeExecuted() {
        synchronized(lock) {
            pendingHomeScheduled = false
            homeEjectedForCurrentCurtain = true
        }
    }

    private fun clearCurtainStateLocked() {
        curtainActive = false
        homeEjectedForCurrentCurtain = false
        pendingHomeScheduled = false
        onCancelPendingHome?.invoke()
    }

    private fun shouldRedirect(pkg: String?): Boolean {
        val now = System.currentTimeMillis()
        val cooldown = if (pkg in BlockDecisionEngine.SETTINGS_PACKAGES) SETTINGS_COOLDOWN_MS else REDIRECT_COOLDOWN_MS
        val cooledDown = now - lastRedirectAtMs > cooldown || pkg != lastRedirectPackage
        if (cooledDown) {
            lastRedirectPackage = pkg
            lastRedirectAtMs = now
        }
        return cooledDown
    }

    private fun openDialerSafe() {
        runCatching {
            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(dialIntent)
        }
    }

    private fun sendHomeIntentSafe() {
        runCatching {
            val home = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(home)
        }
    }

    private fun launchMainApp() {
        runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP,
                )
            }
            context.startActivity(intent)
        }
    }

    private fun launchBlockScreen(blockedPackage: String?, remainingMillis: Long) {
        runCatching {
            val intent = Intent(context, BlockScreenActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP,
                )
                putExtra(BlockScreenActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
                putExtra(BlockScreenActivity.EXTRA_REMAINING_MS, remainingMillis)
            }
            context.startActivity(intent)
        }
    }

    companion object {
        private const val CALL_STATE_CACHE_MS = 600L
        private const val REDIRECT_COOLDOWN_MS = 650L
        private const val SETTINGS_COOLDOWN_MS = 250L
    }
}
