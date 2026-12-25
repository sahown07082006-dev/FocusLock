package com.shawon.focuslock.blocking

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.shawon.focuslock.core.i18n.AppStrings
import com.shawon.focuslock.core.i18n.StringsEn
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
) {
    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Volatile
    private var cachedInCall: Boolean = false

    @Volatile
    private var lastCallCheckElapsedMs: Long = 0L

    private val overlayManager = BlockOverlayManager(
        context = context,
        remainingMillisProvider = currentRemainingMillis,
        isCallActiveProvider = ::isPhoneInCallOrRinging,
        onReturnToApp = { launchBlockScreen(blockedPackage = null, remainingMillis = currentRemainingMillis()) },
        onOpenDialer = ::openDialerSafe,
        stringsProvider = stringsProvider,
    )

    private val _state = MutableStateFlow(BlockingState())
    val state: StateFlow<BlockingState> = _state.asStateFlow()

    private var lastRedirectPackage: String? = null
    private var lastRedirectAtMs: Long = 0L
    private var lastOverlayShownAtMs: Long = 0L

    private val delayedDismissRunnable = Runnable {
        val shouldDismiss = synchronized(lock) {
            if (!isSessionActive() || isPhoneInCallOrRinging()) {
                true
            } else {
                val decision = _state.value.lastDecision
                decision == BlockDecision.ALLOW || decision == BlockDecision.EXEMPT
            }
        }
        if (shouldDismiss) {
            overlayManager.dismiss()
        }
    }

    fun activate(initialBlockedAttempts: Int = 0) {
        systemPackagesResolver.refreshAsync()
        synchronized(lock) {
            _state.value = BlockingState(
                active = true,
                lastDecision = BlockDecision.ALLOW,
                blockedAttemptCount = initialBlockedAttempts.coerceAtLeast(0),
            )
        }
    }

    fun deactivate() {
        mainHandler.removeCallbacks(delayedDismissRunnable)
        synchronized(lock) {
            _state.value = BlockingState(active = false, lastDecision = BlockDecision.ALLOW)
            lastRedirectPackage = null
            lastRedirectAtMs = 0L
            lastOverlayShownAtMs = 0L
        }
        overlayManager.dismiss()
    }

    fun dismissOverlay() {
        mainHandler.removeCallbacks(delayedDismissRunnable)
        overlayManager.dismiss()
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

    fun forceBlockRedirect(packageName: String?, source: DetectionSource) {
        if (!isSessionActive() || isPhoneInCallOrRinging()) {
            overlayManager.dismiss()
            return
        }
        synchronized(lock) {
            mainHandler.removeCallbacks(delayedDismissRunnable)
            val prev = _state.value
            val trigger = shouldRedirect(packageName)
            _state.value = prev.copy(
                active = true,
                lastEvaluatedPackage = packageName,
                lastDecision = BlockDecision.BLOCK,
                lastSource = source,
                blockedAttemptCount = if (trigger) prev.blockedAttemptCount + 1 else prev.blockedAttemptCount,
            )
            if (trigger) {
                val remaining = currentRemainingMillis()
                lastOverlayShownAtMs = System.currentTimeMillis()
                overlayManager.showOrUpdate(remaining)
                launchBlockScreen(blockedPackage = packageName, remainingMillis = remaining)
            }
        }
    }

    fun onForegroundPackageDetected(
        packageName: String?,
        source: DetectionSource,
        onBeforeBlockRedirect: (() -> Unit)? = null,
    ): BlockDecision {
        if (!isSessionActive() || isPhoneInCallOrRinging()) {
            dismissOverlay()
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
        if (decision == BlockDecision.BLOCK) {
            onBeforeBlockRedirect?.invoke()
        }

        synchronized(lock) {
            val prev = _state.value
            val isNewBlock = decision == BlockDecision.BLOCK && shouldRedirect(packageName)
            _state.value = prev.copy(
                active = true,
                lastEvaluatedPackage = packageName,
                lastDecision = decision,
                lastSource = source,
                blockedAttemptCount = if (isNewBlock) prev.blockedAttemptCount + 1 else prev.blockedAttemptCount,
            )
            when (decision) {
                BlockDecision.BLOCK -> {
                    mainHandler.removeCallbacks(delayedDismissRunnable)
                    if (isNewBlock) {
                        val remaining = currentRemainingMillis()
                        lastOverlayShownAtMs = System.currentTimeMillis()
                        overlayManager.showOrUpdate(remaining)
                        launchBlockScreen(blockedPackage = packageName, remainingMillis = remaining)
                    }
                }
                BlockDecision.ALLOW,
                BlockDecision.EXEMPT,
                -> {
                    val sinceShow = System.currentTimeMillis() - lastOverlayShownAtMs
                    if (sinceShow > OVERLAY_GRACE_MS) {
                        mainHandler.removeCallbacks(delayedDismissRunnable)
                        overlayManager.dismiss()
                    } else {
                        mainHandler.removeCallbacks(delayedDismissRunnable)
                        mainHandler.postDelayed(
                            delayedDismissRunnable,
                            (OVERLAY_GRACE_MS - sinceShow).coerceAtLeast(60L),
                        )
                    }
                }
                BlockDecision.UNKNOWN,
                BlockDecision.PROTECTION_UNAVAILABLE,
                -> Unit
            }
        }
        return decision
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
        try {
            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(dialIntent)
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun launchBlockScreen(blockedPackage: String?, remainingMillis: Long) {
        try {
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
        } catch (_: Exception) {
            // Overlay + GLOBAL_ACTION_HOME still enforce blocking cleanly.
        }
    }

    companion object {
        private const val CALL_STATE_CACHE_MS = 600L
        private const val REDIRECT_COOLDOWN_MS = 650L
        private const val SETTINGS_COOLDOWN_MS = 250L
        private const val OVERLAY_GRACE_MS = 450L
    }
}
