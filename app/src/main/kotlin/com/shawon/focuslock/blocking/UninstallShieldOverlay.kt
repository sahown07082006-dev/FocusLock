package com.shawon.focuslock.blocking

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Zero-permission touch-absorbing shield (TYPE_ACCESSIBILITY_OVERLAY).
 * Uses FLAG_NOT_FOCUSABLE without FLAG_NOT_TOUCHABLE so:
 * 1) 100% of screen touches are swallowed immediately in <2ms.
 * 2) GLOBAL_ACTION_BACK and rootInActiveWindow continue targeting Settings / Launcher cleanly.
 */
class UninstallShieldOverlay(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayView: LinearLayout? = null
    private var titleView: TextView? = null
    private var subtitleView: TextView? = null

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
        if (Looper.myLooper() == Looper.getMainLooper()) {
            hideNow()
        } else {
            mainHandler.post { hideNow() }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showNow(title: String, subtitle: String, durationMs: Long) {
        val wm = windowManager ?: return
        mainHandler.removeCallbacks(autoHideRunnable)

        if (overlayView != null) {
            titleView?.text = title
            subtitleView?.text = subtitle
            mainHandler.postDelayed(autoHideRunnable, durationMs)
            return
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F5101714"))
            val pad = dp(28)
            setPadding(pad, pad, pad, pad)
            isClickable = true
            isFocusable = false
            setOnTouchListener { _, _ -> true }
        }

        val badge = TextView(context).apply {
            text = "FOCUSLOCK GUARD"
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
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
        }

        runCatching {
            wm.addView(container, params)
            overlayView = container
            titleView = heading
            subtitleView = sub
            mainHandler.postDelayed(autoHideRunnable, durationMs)
        }
    }

    private fun hideNow() {
        mainHandler.removeCallbacks(autoHideRunnable)
        val view = overlayView ?: return
        overlayView = null
        titleView = null
        subtitleView = null
        runCatching { windowManager?.removeViewImmediate(view) }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
    }
}
