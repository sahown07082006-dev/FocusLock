package com.shawon.focuslock.blocking

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.shawon.focuslock.R
import com.shawon.focuslock.core.i18n.AppStrings
import com.shawon.focuslock.core.i18n.StringsEn
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.TimeUtils

class BlockOverlayManager(
    private val context: Context,
    private val remainingMillisProvider: () -> Long,
    private val isCallActiveProvider: () -> Boolean,
    private val onReturnToApp: () -> Unit,
    private val onGoHome: () -> Unit,
    private val onOpenDialer: () -> Unit,
    private val stringsProvider: () -> AppStrings = { StringsEn },
    private val isDarkThemeProvider: () -> Boolean = { true },
    private val currentIntentionProvider: () -> String? = { null },
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

    private var overlayView: View? = null
    private var cardView: LinearLayout? = null
    private var timerTextView: TextView? = null
    private var badgeView: TextView? = null
    private var titleView: TextView? = null
    private var subtitleView: TextView? = null
    private var attemptView: TextView? = null
    private var returnBtnView: Button? = null
    private var homeBtnView: Button? = null
    private var dialerBtnView: Button? = null

    private var isShowing = false
    private var isDismissing = false
    private var currentDarkTheme = true
    private var pendingRemoveRunnable: Runnable? = null

    private val tickerRunnable = object : Runnable {
        override fun run() {
            if (!isShowing || overlayView == null || isDismissing) return
            val rem = remainingMillisProvider()
            if (isCallActiveProvider() || rem <= 0L) {
                dismissImmediateNow()
                return
            }
            timerTextView?.text = TimeUtils.formatCountdown(rem)
            mainHandler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    fun isVisible(): Boolean = isShowing && !isDismissing && overlayView != null

    fun showOrUpdate(remainingMillis: Long, blockedAttemptCount: Int = 0): Boolean {
        if (isCallActiveProvider() || remainingMillis <= 0L || !PermissionManager.isOverlayGranted(context)) {
            dismissImmediate()
            return false
        }
        val wm = windowManager ?: return false
        mainHandler.post {
            try {
                if (isCallActiveProvider()) {
                    dismissImmediateNow()
                    return@post
                }
                val wantDark = isDarkThemeProvider()
                val strings = stringsProvider()
                val ss = strings.session

                if (overlayView != null && currentDarkTheme != wantDark) {
                    removeViewImmediateSafely(overlayView)
                    clearRefs()
                }

                if (isShowing && overlayView != null) {
                    if (isDismissing) {
                        isDismissing = false
                        pendingRemoveRunnable?.let { mainHandler.removeCallbacks(it) }
                        pendingRemoveRunnable = null
                        overlayView?.animate()?.cancel()
                        overlayView?.alpha = 1f
                        cardView?.animate()?.cancel()
                        cardView?.scaleX = 1f
                        cardView?.scaleY = 1f
                    }
                    updateTexts(strings, remainingMillis, blockedAttemptCount)
                    mainHandler.removeCallbacks(tickerRunnable)
                    mainHandler.postDelayed(tickerRunnable, TICK_INTERVAL_MS)
                    return@post
                }

                currentDarkTheme = wantDark
                val view = buildOverlayView(remainingMillis, blockedAttemptCount, wantDark, strings)
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT,
                ).apply { gravity = Gravity.CENTER }

                view.alpha = 0f
                cardView?.scaleX = 0.96f
                cardView?.scaleY = 0.96f

                wm.addView(view, params)
                overlayView = view
                isShowing = true
                isDismissing = false

                view.animate()
                    .alpha(1f)
                    .setDuration(FADE_IN_MS)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
                cardView?.animate()
                    ?.scaleX(1f)
                    ?.scaleY(1f)
                    ?.setDuration(CARD_SCALE_IN_MS)
                    ?.setInterpolator(DecelerateInterpolator())
                    ?.start()

                mainHandler.removeCallbacks(tickerRunnable)
                mainHandler.postDelayed(tickerRunnable, TICK_INTERVAL_MS)
            } catch (_: Exception) {
                mainHandler.removeCallbacks(tickerRunnable)
                clearRefs()
            }
        }
        return true
    }

    fun dismiss() {
        mainHandler.post { dismissAnimatedNow() }
    }

    fun dismissImmediate() {
        mainHandler.post { dismissImmediateNow() }
    }

    private fun updateTexts(strings: AppStrings, remainingMillis: Long, blockedAttemptCount: Int) {
        val ss = strings.session
        badgeView?.text = ss.overlayBadge
        titleView?.text = ss.choseToFocus
        val intention = currentIntentionProvider()?.trim()
        subtitleView?.text = if (!intention.isNullOrEmpty()) intention else ss.overlaySubtitle
        timerTextView?.text = TimeUtils.formatCountdown(remainingMillis)
        returnBtnView?.text = ss.returnToApp
        homeBtnView?.text = ss.homeScreen
        dialerBtnView?.text = ss.emergencyDialer
        if (blockedAttemptCount > 0) {
            attemptView?.visibility = View.VISIBLE
            attemptView?.text = if (strings.isBangla) {
                "চেষ্টা #$blockedAttemptCount"
            } else {
                "Attempt #$blockedAttemptCount"
            }
        } else {
            attemptView?.visibility = View.GONE
        }
    }

    private fun dismissAnimatedNow() {
        mainHandler.removeCallbacks(tickerRunnable)
        val view = overlayView ?: return
        if (isDismissing) return
        isDismissing = true

        val endCleanup = Runnable {
            pendingRemoveRunnable = null
            if (overlayView === view && isDismissing) {
                removeViewImmediateSafely(view)
                clearRefs()
            }
        }
        pendingRemoveRunnable = endCleanup
        mainHandler.postDelayed(endCleanup, FADE_OUT_MS + 45L)

        view.animate().cancel()
        view.animate()
            .alpha(0f)
            .setDuration(FADE_OUT_MS)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                pendingRemoveRunnable?.let { mainHandler.removeCallbacks(it) }
                pendingRemoveRunnable = null
                if (overlayView === view && isDismissing) {
                    removeViewImmediateSafely(view)
                    clearRefs()
                }
            }
            .start()
    }

    private fun dismissImmediateNow() {
        mainHandler.removeCallbacks(tickerRunnable)
        pendingRemoveRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRemoveRunnable = null
        val view = overlayView ?: return
        view.animate().cancel()
        cardView?.animate()?.cancel()
        removeViewImmediateSafely(view)
        clearRefs()
    }

    private fun removeViewImmediateSafely(view: View?) {
        if (view == null) return
        try {
            windowManager?.removeViewImmediate(view)
        } catch (_: Exception) {
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
                // Safe ignore
            }
        }
    }

    private fun clearRefs() {
        overlayView = null
        cardView = null
        timerTextView = null
        badgeView = null
        titleView = null
        subtitleView = null
        attemptView = null
        returnBtnView = null
        homeBtnView = null
        dialerBtnView = null
        isShowing = false
        isDismissing = false
    }

    private fun loadTypeface(resId: Int, fallback: Typeface): Typeface {
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: fallback
    }

    private fun buildOverlayView(
        remainingMillis: Long,
        blockedAttemptCount: Int,
        isDark: Boolean,
        strings: AppStrings,
    ): View {
        val ss = strings.session
        val tfMedium = loadTypeface(R.font.hind_siliguri_medium, Typeface.DEFAULT_BOLD)
        val tfRegular = loadTypeface(R.font.hind_siliguri_regular, Typeface.DEFAULT)
        val tfLight = loadTypeface(R.font.hind_siliguri_light, Typeface.create("sans-serif-light", Typeface.NORMAL))

        val scrimColor = Color.parseColor(if (isDark) "#F2101714" else "#F2F5F7F3")
        val cardColor = Color.parseColor(if (isDark) "#FF18211B" else "#FFFFFFFF")
        val strokeColor = Color.parseColor(if (isDark) "#FF2A362E" else "#FFE1E8DF")
        val primaryText = Color.parseColor(if (isDark) "#FFF0F5F0" else "#FF19251D")
        val secondaryText = Color.parseColor(if (isDark) "#FFA0AEA3" else "#FF5D6C61")
        val accentColor = Color.parseColor(if (isDark) "#FFA5D6AE" else "#FF315C40")
        val onAccentColor = Color.parseColor(if (isDark) "#FF0E1D13" else "#FFFFFFFF")
        val secondaryBtnBg = Color.parseColor(if (isDark) "#FF202B23" else "#FFEDF2EC")
        val badgeBg = Color.parseColor(if (isDark) "#22A5D6AE" else "#17315C40")

        val root = FrameLayout(context).apply {
            setBackgroundColor(scrimColor)
            isClickable = true
            isFocusable = false
        }
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(26), dp(28), dp(26), dp(24))
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), strokeColor)
            }
        }
        val badge = TextView(context).apply {
            text = ss.overlayBadge
            setTextColor(accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = tfMedium
            letterSpacing = 0.06f
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = GradientDrawable().apply {
                setColor(badgeBg)
                cornerRadius = dp(999).toFloat()
            }
        }
        val title = TextView(context).apply {
            text = ss.choseToFocus
            setTextColor(primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = tfMedium
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(6))
        }
        val intention = currentIntentionProvider()?.trim()
        val subtitle = TextView(context).apply {
            text = if (!intention.isNullOrEmpty()) intention else ss.overlaySubtitle
            setTextColor(if (!intention.isNullOrEmpty()) accentColor else secondaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = if (!intention.isNullOrEmpty()) tfMedium else tfRegular
            gravity = Gravity.CENTER
        }
        val attempt = TextView(context).apply {
            text = if (strings.isBangla) "চেষ্টা #$blockedAttemptCount" else "Attempt #$blockedAttemptCount"
            setTextColor(secondaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = tfRegular
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
            visibility = if (blockedAttemptCount > 0) View.VISIBLE else View.GONE
        }
        val timer = TextView(context).apply {
            text = TimeUtils.formatCountdown(remainingMillis)
            setTextColor(primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
            typeface = tfLight
            fontFeatureSettings = "tnum"
            setPadding(0, dp(18), 0, dp(22))
        }
        val returnBtn = Button(context).apply {
            text = ss.returnToApp
            isAllCaps = false
            setTextColor(onAccentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = tfMedium
            stateListAnimator = null
            elevation = 0f
            minimumHeight = dp(50)
            background = GradientDrawable().apply {
                setColor(accentColor)
                cornerRadius = dp(16).toFloat()
            }
            setPadding(dp(20), dp(10), dp(20), dp(10))
            setOnClickListener {
                dismissImmediateNow()
                onReturnToApp()
            }
        }
        val homeBtn = Button(context).apply {
            text = ss.homeScreen
            isAllCaps = false
            setTextColor(primaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = tfMedium
            stateListAnimator = null
            elevation = 0f
            minimumHeight = dp(48)
            background = GradientDrawable().apply {
                setColor(secondaryBtnBg)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), strokeColor)
            }
            setPadding(dp(20), dp(10), dp(20), dp(10))
            setOnClickListener {
                onGoHome()
                mainHandler.postDelayed({ dismissAnimatedNow() }, 40L)
            }
        }
        val dialerBtn = Button(context).apply {
            text = ss.emergencyDialer
            isAllCaps = false
            setTextColor(secondaryText)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = tfMedium
            stateListAnimator = null
            elevation = 0f
            minimumHeight = dp(42)
            background = null
            setPadding(dp(16), dp(8), dp(16), dp(4))
            setOnClickListener {
                dismissImmediateNow()
                onOpenDialer()
            }
        }

        cardView = card
        badgeView = badge
        titleView = title
        subtitleView = subtitle
        attemptView = attempt
        timerTextView = timer
        returnBtnView = returnBtn
        homeBtnView = homeBtn
        dialerBtnView = dialerBtn

        card.addView(badge)
        card.addView(title)
        card.addView(subtitle)
        card.addView(attempt)
        card.addView(timer)
        card.addView(returnBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50)))
        card.addView(homeBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(10) })
        card.addView(dialerBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(42)).apply { topMargin = dp(6) })

        root.addView(
            card,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ).apply { setMargins(dp(24), dp(24), dp(24), dp(24)) },
        )
        return root
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        context.resources.displayMetrics,
    ).toInt()

    companion object {
        private const val TICK_INTERVAL_MS = 1_000L
        private const val FADE_IN_MS = 140L
        private const val CARD_SCALE_IN_MS = 160L
        private const val FADE_OUT_MS = 120L
    }
}
