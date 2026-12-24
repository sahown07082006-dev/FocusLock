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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.shawon.focuslock.core.i18n.AppStrings
import com.shawon.focuslock.core.i18n.StringsEn
import com.shawon.focuslock.core.permissions.PermissionManager
import com.shawon.focuslock.core.time.TimeUtils

class BlockOverlayManager(
    private val context: Context,
    private val remainingMillisProvider: () -> Long,
    private val isCallActiveProvider: () -> Boolean,
    private val onReturnToApp: () -> Unit,
    private val onOpenDialer: () -> Unit,
    private val stringsProvider: () -> AppStrings = { StringsEn },
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

    private var overlayView: View? = null
    private var timerTextView: TextView? = null
    private var badgeView: TextView? = null
    private var titleView: TextView? = null
    private var subtitleView: TextView? = null
    private var returnBtnView: Button? = null
    private var dialerBtnView: Button? = null
    private var isShowing = false

    private val tickerRunnable = object : Runnable {
        override fun run() {
            if (!isShowing || overlayView == null) return
            if (isCallActiveProvider()) {
                dismissNow()
                return
            }
            timerTextView?.text = TimeUtils.formatCountdown(remainingMillisProvider())
            mainHandler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    fun showOrUpdate(remainingMillis: Long): Boolean {
        if (isCallActiveProvider() || !PermissionManager.isOverlayGranted(context)) {
            dismiss()
            return false
        }
        val wm = windowManager ?: return false
        mainHandler.post {
            try {
                if (isCallActiveProvider()) {
                    dismissNow()
                    return@post
                }
                if (isShowing && overlayView != null) {
                    val ss = stringsProvider().session
                    badgeView?.text = ss.overlayBadge
                    titleView?.text = ss.choseToFocus
                    subtitleView?.text = ss.overlaySubtitle
                    returnBtnView?.text = ss.returnToApp
                    dialerBtnView?.text = ss.emergencyDialer
                    timerTextView?.text = TimeUtils.formatCountdown(remainingMillis)
                    return@post
                }
                val view = buildOverlayView(remainingMillis)
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT,
                ).apply { gravity = Gravity.CENTER }
                wm.addView(view, params)
                overlayView = view
                isShowing = true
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
        mainHandler.post { dismissNow() }
    }

    private fun dismissNow() {
        mainHandler.removeCallbacks(tickerRunnable)
        val view = overlayView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        } finally {
            clearRefs()
        }
    }

    private fun clearRefs() {
        overlayView = null
        timerTextView = null
        badgeView = null
        titleView = null
        subtitleView = null
        returnBtnView = null
        dialerBtnView = null
        isShowing = false
    }

    private fun buildOverlayView(remainingMillis: Long): View {
        val ss = stringsProvider().session
        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#EB101714"))
            isClickable = true
            isFocusable = false
        }
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(32), dp(28), dp(32))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF18211B"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#FF2A362E"))
            }
        }
        val badge = TextView(context).apply {
            text = ss.overlayBadge
            setTextColor(Color.parseColor("#FFA5D6AE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        val title = TextView(context).apply {
            text = ss.choseToFocus
            setTextColor(Color.parseColor("#FFF0F5F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(6))
        }
        val subtitle = TextView(context).apply {
            text = ss.overlaySubtitle
            setTextColor(Color.parseColor("#FFA0AEA3"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
        }
        val timer = TextView(context).apply {
            text = TimeUtils.formatCountdown(remainingMillis)
            setTextColor(Color.parseColor("#FFF0F5F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 42f)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
            setPadding(0, dp(22), 0, dp(24))
        }
        val returnBtn = Button(context).apply {
            text = ss.returnToApp
            isAllCaps = false
            setTextColor(Color.parseColor("#FF0E1D13"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            minimumHeight = dp(52)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFA5D6AE"))
                cornerRadius = dp(16).toFloat()
            }
            setPadding(dp(24), dp(12), dp(24), dp(12))
            setOnClickListener {
                dismiss()
                onReturnToApp()
            }
        }
        val dialerBtn = Button(context).apply {
            text = ss.emergencyDialer
            isAllCaps = false
            setTextColor(Color.parseColor("#FFF0F5F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            minimumHeight = dp(48)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF202B23"))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#FF2A362E"))
            }
            setPadding(dp(24), dp(10), dp(24), dp(10))
            setOnClickListener {
                dismiss()
                onOpenDialer()
            }
        }
        badgeView = badge
        titleView = title
        subtitleView = subtitle
        timerTextView = timer
        returnBtnView = returnBtn
        dialerBtnView = dialerBtn

        card.addView(badge)
        card.addView(title)
        card.addView(subtitle)
        card.addView(timer)
        card.addView(returnBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)))
        card.addView(dialerBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply { topMargin = dp(10) })
        root.addView(card, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply {
            setMargins(dp(24), dp(24), dp(24), dp(24))
        })
        return root
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), context.resources.displayMetrics,
    ).toInt()

    companion object {
        private const val TICK_INTERVAL_MS = 1_000L
    }
}
