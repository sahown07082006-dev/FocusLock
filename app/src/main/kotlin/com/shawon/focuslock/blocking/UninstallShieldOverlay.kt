package com.shawon.focuslock.blocking

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.shawon.focuslock.FocusLockApp
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.domain.model.AppLanguage

class UninstallShieldOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: LinearLayout? = null
    private var badgeView: TextView? = null
    private var titleView: TextView? = null
    private var subtitleView: TextView? = null
    private var shownStartElapsedMs: Long = 0L

    private val autoHideRunnable = Runnable { hideNow() }

    fun show(
        title: String = "Protection Locked",
        subtitle: String = "Returning to home screen...",
        durationMs: Long = 2_200L,
    ) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showNow(title, subtitle, durationMs)
        } else {
            mainHandler.post { showNow(title, subtitle, durationMs) }
        }
    }

    fun hide() {
        if (Looper.myLooper() == Looper.getMainLooper()) hideNow() else mainHandler.post { hideNow() }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showNow(title: String, subtitle: String, durationMs: Long) {
        val wm = windowManager ?: return
        mainHandler.removeCallbacks(autoHideRunnable)
        val lang = (context.applicationContext as? FocusLockApp)?.container?.preferencesStore?.current()?.language ?: AppLanguage.SYSTEM
        val guardBadgeText = AppStringsProvider.get(context, lang).session.guardBadge

        if (overlayView != null) {
            badgeView?.text = guardBadgeText
            titleView?.text = title
            subtitleView?.text = subtitle
            val elapsed = SystemClock.elapsedRealtime() - shownStartElapsedMs
            val cappedRemaining = (MAX_CONTINUOUS_HOLD_MS - elapsed).coerceIn(150L, durationMs)
            mainHandler.postDelayed(autoHideRunnable, cappedRemaining)
            return
        }
        shownStartElapsedMs = SystemClock.elapsedRealtime()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F5101714"))
            setPadding(dp(28), dp(28), dp(28), dp(28))
            isClickable = true
            isFocusable = false
            setOnTouchListener { _, _ -> true }
        }
        val badge = TextView(context).apply {
            text = guardBadgeText
            setTextColor(Color.parseColor("#FFA5D6AE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
        }
        val heading = TextView(context).apply {
            text = title
            setTextColor(Color.parseColor("#FFF0F5F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(6))
        }
        val sub = TextView(context).apply {
            text = subtitle
            setTextColor(Color.parseColor("#FFA0AEA3"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
        }
        container.addView(badge)
        container.addView(heading)
        container.addView(sub)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.CENTER }

        runCatching {
            wm.addView(container, params)
            overlayView = container
            badgeView = badge
            titleView = heading
            subtitleView = sub
            mainHandler.postDelayed(autoHideRunnable, durationMs)
        }
    }

    private fun hideNow() {
        mainHandler.removeCallbacks(autoHideRunnable)
        val view = overlayView ?: return
        overlayView = null
        badgeView = null
        titleView = null
        subtitleView = null
        runCatching { windowManager?.removeViewImmediate(view) }
    }

    companion object {
        private const val MAX_CONTINUOUS_HOLD_MS = 2_600L
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics,
    ).toInt()
}
