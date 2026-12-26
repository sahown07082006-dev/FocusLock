package com.shawon.focuslock.core.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.shawon.focuslock.R
import com.shawon.focuslock.core.i18n.AppStringsProvider
import com.shawon.focuslock.core.time.TimeUtils
import com.shawon.focuslock.domain.model.DailyFocusSummary
import com.shawon.focuslock.domain.model.SessionRecord
import com.shawon.focuslock.domain.model.SessionStatus
import com.shawon.focuslock.domain.usecase.StatsCalculator
import java.io.File
import java.io.FileOutputStream

enum class ShareCardMode {
    TODAY,
    WEEK,
    MONTH,
    ALL_TIME,
    PROMO,
}

enum class ShareCardTheme {
    DARK_SAGE,
    LIGHT_EDITORIAL,
    CHARCOAL,
}

data class ShareCardData(
    val mode: ShareCardMode,
    val focusedMs: Long,
    val completedSessions: Int,
    val blockedAttempts: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val towerFloors: Int,
    val qualifyingDaysInRange: Int,
    val dailyGoalMinutes: Int,
    val avgSessionMs: Long,
    val last7Days: List<DailyFocusSummary>,
    val dateRangeLabel: String,
) {
    val hasRealData: Boolean
        get() = mode == ShareCardMode.PROMO || focusedMs > 0L || completedSessions > 0
}

private data class CardColors(
    val bg: Int,
    val card: Int,
    val elevated: Int,
    val stroke: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accent: Int,
    val accentSoft: Int,
    val success: Int,
)

object ShareCardRenderer {

    private const val SIZE_PX = 1080

    fun buildData(
        mode: ShareCardMode,
        sessions: List<SessionRecord>,
        dailyGoalMinutes: Int,
        qualifyingMinutesPerDay: Int,
        isBangla: Boolean,
    ): ShareCardData {
        val todayKey = TimeUtils.todayDayKey()
        val nowMs = System.currentTimeMillis()
        val stats = StatsCalculator.calculate(
            sessions = sessions,
            qualifyingMinutesPerDay = qualifyingMinutesPerDay,
            todayDayKey = todayKey,
            historyDays = 30,
        )
        val terminal = sessions.filter { it.status.isTerminal }

        val startKey = when (mode) {
            ShareCardMode.TODAY -> todayKey
            ShareCardMode.WEEK -> TimeUtils.dayKeyOffset(todayKey, -6)
            ShareCardMode.MONTH -> TimeUtils.dayKeyOffset(todayKey, -29)
            ShareCardMode.ALL_TIME, ShareCardMode.PROMO -> "0000-00-00"
        }

        val scopedTerminal = if (mode == ShareCardMode.ALL_TIME || mode == ShareCardMode.PROMO) {
            terminal
        } else {
            terminal.filter { it.dayKey >= startKey }
        }

        val completedInRange = scopedTerminal.count { it.status == SessionStatus.COMPLETED }
        val blockedInRange = scopedTerminal.sumOf { it.blockedAttempts.coerceAtLeast(0) }
        val monthDays = stats.dailyHistory.takeLast(30)
        val weekDays = stats.dailyHistory.takeLast(7)

        val focusedMs = when (mode) {
            ShareCardMode.TODAY -> stats.todayFocusedMs
            ShareCardMode.WEEK -> stats.weeklyFocusedMs
            ShareCardMode.MONTH -> monthDays.sumOf { it.totalFocusedMs }
            ShareCardMode.ALL_TIME, ShareCardMode.PROMO -> stats.totalFocusedMs
        }

        val qualifyingDays = when (mode) {
            ShareCardMode.TODAY -> if (stats.dailyHistory.lastOrNull()?.goalMet == true) 1 else 0
            ShareCardMode.WEEK -> weekDays.count { it.goalMet }
            ShareCardMode.MONTH -> monthDays.count { it.goalMet }
            ShareCardMode.ALL_TIME, ShareCardMode.PROMO -> stats.towerFloors
        }

        val dateLabel = when (mode) {
            ShareCardMode.TODAY -> TimeUtils.formatDateWithAsciiDigits(nowMs, "EEE, MMM d, yyyy", isBangla)
            ShareCardMode.WEEK -> if (isBangla) "গত 7 দিন" else "Last 7 days"
            ShareCardMode.MONTH -> if (isBangla) "গত 30 দিন" else "Last 30 days"
            ShareCardMode.ALL_TIME -> if (isBangla) "সর্বমোট যাত্রা" else "All-time journey"
            ShareCardMode.PROMO -> "Android 8.0+ • Offline"
        }

        return ShareCardData(
            mode = mode,
            focusedMs = focusedMs,
            completedSessions = completedInRange,
            blockedAttempts = blockedInRange,
            currentStreakDays = stats.currentStreakDays,
            longestStreakDays = stats.longestStreakDays,
            towerFloors = stats.towerFloors,
            qualifyingDaysInRange = qualifyingDays,
            dailyGoalMinutes = dailyGoalMinutes.coerceAtLeast(1),
            avgSessionMs = stats.averageSessionMs,
            last7Days = weekDays,
            dateRangeLabel = dateLabel,
        )
    }

    fun render(
        context: Context,
        data: ShareCardData,
        theme: ShareCardTheme,
        isBangla: Boolean,
        customNote: String = "",
        showBlockedCount: Boolean = true,
    ): Bitmap {
        val c = colorsFor(theme)
        val bmp = Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val tfBold = loadFont(context, R.font.hind_siliguri_bold, Typeface.BOLD)
        val tfSemi = loadFont(context, R.font.hind_siliguri_semibold, Typeface.BOLD)
        val tfMed = loadFont(context, R.font.hind_siliguri_medium, Typeface.NORMAL)
        val tfReg = loadFont(context, R.font.hind_siliguri_regular, Typeface.NORMAL)

        val t = AppStringsProvider.forBangla(isBangla).time
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Outer canvas background
        canvas.drawColor(c.bg)

        // Subtle outer glow circle top-right (minimal depth)
        paint.color = c.accentSoft
        canvas.drawCircle(SIZE_PX * 0.88f, SIZE_PX * 0.14f, 240f, paint)

        // Main rounded card surface
        val cardRect = RectF(56f, 56f, SIZE_PX - 56f, SIZE_PX - 56f)
        paint.style = Paint.Style.FILL
        paint.color = c.card
        canvas.drawRoundRect(cardRect, 48f, 48f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = c.stroke
        canvas.drawRoundRect(cardRect, 48f, 48f, paint)
        paint.style = Paint.Style.FILL

        val padX = 112f
        val contentRight = SIZE_PX - padX
        val contentWidth = contentRight - padX

        // Header: brand mark + FocusLock + mode badge
        drawBrandMark(canvas, padX, 118f, 64f, c)
        val brandPaint = textPaint(c.textPrimary, 40f, tfSemi)
        canvas.drawText("FocusLock", padX + 82f, 163f, brandPaint)

        val badgeText = when (data.mode) {
            ShareCardMode.TODAY -> if (isBangla) "আজকের ফোকাস" else "TODAY"
            ShareCardMode.WEEK -> if (isBangla) "7 দিনের রিপোর্ট" else "7 DAYS"
            ShareCardMode.MONTH -> if (isBangla) "30 দিনের রিপোর্ট" else "30 DAYS"
            ShareCardMode.ALL_TIME -> if (isBangla) "সর্বমোট" else "ALL TIME"
            ShareCardMode.PROMO -> if (isBangla) "ওপেন সোর্স" else "OPEN SOURCE"
        }
        drawPill(canvas, contentRight, 122f, badgeText, tfSemi, 24f, c.accent, c.accentSoft, alignRight = true)

        val datePaint = textPaint(c.textMuted, 26f, tfMed)
        canvas.drawText(data.dateRangeLabel, padX, 224f, datePaint)

        // Hairline under header
        paint.color = c.stroke
        paint.strokeWidth = 2f
        canvas.drawLine(padX, 258f, contentRight, 258f, paint)

        if (data.mode == ShareCardMode.PROMO) {
            drawPromoBody(canvas, padX, contentWidth, isBangla, c, tfBold, tfSemi, tfReg)
        } else {
            drawProgressBody(canvas, padX, contentWidth, data, isBangla, showBlockedCount, t, c, tfBold, tfSemi, tfMed, tfReg)
        }

        // Optional personal note
        val noteClean = customNote.trim().take(68)
        if (noteClean.isNotEmpty()) {
            val noteRect = RectF(padX, 790f, contentRight, 876f)
            paint.color = c.elevated
            canvas.drawRoundRect(noteRect, 22f, 22f, paint)
            drawWrappedText(
                canvas = canvas,
                text = "\"$noteClean\"",
                x = padX + 26f,
                y = 813f,
                width = (contentWidth - 52f).toInt(),
                paint = textPaint(c.textPrimary, 26f, tfMed),
                align = Layout.Alignment.ALIGN_CENTER,
                maxLines = 2,
            )
        }

        // Footer divider & branding
        paint.color = c.stroke
        paint.strokeWidth = 2f
        canvas.drawLine(padX, 906f, contentRight, 906f, paint)

        val footLeft = textPaint(c.textSecondary, 24f, tfMed)
        canvas.drawText(
            if (isBangla) "অফলাইন • অ্যাড-ফ্রি • ফ্রি ও ওপেন সোর্স" else "Offline • Ad-Free • Open Source",
            padX,
            954f,
            footLeft,
        )
        val footRight = textPaint(c.accent, 23f, tfSemi)
        footRight.textAlign = Paint.Align.RIGHT
        canvas.drawText(CommunityLinks.GITHUB_DISPLAY, contentRight, 954f, footRight)

        return bmp
    }

    private fun drawPromoBody(
        canvas: Canvas,
        padX: Float,
        contentWidth: Float,
        isBangla: Boolean,
        c: CardColors,
        tfBold: Typeface,
        tfSemi: Typeface,
        tfReg: Typeface,
    ) {
        drawWrappedText(
            canvas = canvas,
            text = if (isBangla) "নিজের সময়\nনিজের হাতে নিন।" else "Take back\nyour time.",
            x = padX,
            y = 304f,
            width = contentWidth.toInt(),
            paint = textPaint(c.textPrimary, 72f, tfBold),
            align = Layout.Alignment.ALIGN_NORMAL,
            maxLines = 2,
        )
        drawWrappedText(
            canvas = canvas,
            text = if (isBangla) {
                "পড়াশোনা ও কাজের সময় অমনোযোগী অ্যাপ ব্লক করার জন্য শান্ত, নিরাপদ ও সম্পূর্ণ অফলাইন ফোকাস গার্ড।"
            } else {
                "A calm, strict Android app blocker built for deep study & work — private, fast, and completely offline."
            },
            x = padX,
            y = 500f,
            width = contentWidth.toInt(),
            paint = textPaint(c.textSecondary, 29f, tfReg),
            align = Layout.Alignment.ALIGN_NORMAL,
            maxLines = 2,
        )

        val features = if (isBangla) {
            listOf(
                "100% অফলাইন ও ব্যক্তিগত" to "কোনো অ্যাকাউন্ট বা ট্র্যাকিং নেই",
                "কঠোর মোড ও আনইনস্টল লক" to "ইমপালসিভ আনইনস্টল ঠেকায়",
                "রুটিন ও পোমোডোরো" to "সময়মতো স্বয়ংক্রিয় সেশন",
                "বাংলা + English" to "সহজ গাইড ও ফোকাস টাওয়ার",
            )
        } else {
            listOf(
                "100% Offline & Private" to "No accounts, ads, or telemetry",
                "Strict & Uninstall Lock" to "Stops impulsive exits & bypasses",
                "Routines & Pomodoro" to "Automated scheduled focus blocks",
                "English + বাংলা" to "Full bilingual UI & Focus Tower",
            )
        }

        val gap = 24f
        val tileW = (contentWidth - gap) / 2f
        val tileH = 112f
        val startY = 612f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        features.forEachIndexed { i, (title, sub) ->
            val col = i % 2
            val row = i / 2
            val left = padX + col * (tileW + gap)
            val top = startY + row * (tileH + gap)
            paint.color = c.elevated
            canvas.drawRoundRect(RectF(left, top, left + tileW, top + tileH), 24f, 24f, paint)
            canvas.drawText(title, left + 24f, top + 48f, textPaint(c.accent, 25f, tfSemi))
            canvas.drawText(sub, left + 24f, top + 84f, textPaint(c.textSecondary, 20f, tfReg))
        }
    }

    private fun drawProgressBody(
        canvas: Canvas,
        padX: Float,
        contentWidth: Float,
        data: ShareCardData,
        isBangla: Boolean,
        showBlockedCount: Boolean,
        t: com.shawon.focuslock.core.i18n.TimeStrings,
        c: CardColors,
        tfBold: Typeface,
        tfSemi: Typeface,
        tfMed: Typeface,
        tfReg: Typeface,
    ) {
        val labelText = when (data.mode) {
            ShareCardMode.TODAY -> if (isBangla) "আজকের মোট ফোকাস" else "FOCUSED TODAY"
            ShareCardMode.WEEK -> if (isBangla) "গত 7 দিনের ফোকাস" else "WEEKLY FOCUS"
            ShareCardMode.MONTH -> if (isBangla) "গত 30 দিনের ফোকাস" else "MONTHLY FOCUS"
            else -> if (isBangla) "সর্বমোট ফোকাস সময়" else "TOTAL FOCUS TIME"
        }
        canvas.drawText(labelText, padX, 326f, textPaint(c.textMuted, 26f, tfMed))

        val heroValue = TimeUtils.formatDurationMillisShort(data.focusedMs, t)
        val heroPaint = textPaint(c.textPrimary, if (heroValue.length > 7) 82f else 98f, tfBold)
        canvas.drawText(heroValue, padX, 428f, heroPaint)

        val visualTop = 456f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (data.mode) {
            ShareCardMode.TODAY -> {
                val goalMs = data.dailyGoalMinutes * 60_000L
                val frac = (data.focusedMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f)
                val pct = (frac * 100f).toInt().coerceIn(0, 100)
                val track = RectF(padX, visualTop + 34f, padX + contentWidth, visualTop + 62f)
                paint.color = c.elevated
                canvas.drawRoundRect(track, 14f, 14f, paint)
                if (frac > 0f) {
                    val fillW = (contentWidth * frac).coerceAtLeast(28f)
                    paint.color = if (frac >= 1f) c.success else c.accent
                    canvas.drawRoundRect(RectF(padX, visualTop + 34f, padX + fillW, visualTop + 62f), 14f, 14f, paint)
                }
                val goalText = if (isBangla) {
                    "দৈনিক লক্ষ্য: $pct% (${data.dailyGoalMinutes}${t.unitMin})"
                } else {
                    "Daily goal: $pct% of ${data.dailyGoalMinutes}${t.unitMin}"
                }
                canvas.drawText(goalText, padX, visualTop + 106f, textPaint(c.textSecondary, 25f, tfMed))
            }
            ShareCardMode.WEEK -> {
                drawMiniBarChart(canvas, padX, visualTop, contentWidth, 128f, data.last7Days, t, c, tfMed)
            }
            ShareCardMode.MONTH -> {
                val pctDays = ((data.qualifyingDaysInRange.toFloat() / 30f) * 100f).toInt().coerceIn(0, 100)
                val track = RectF(padX, visualTop + 34f, padX + contentWidth, visualTop + 62f)
                paint.color = c.elevated
                canvas.drawRoundRect(track, 14f, 14f, paint)
                val frac = (data.qualifyingDaysInRange / 30f).coerceIn(0f, 1f)
                if (frac > 0f) {
                    paint.color = c.success
                    canvas.drawRoundRect(RectF(padX, visualTop + 34f, padX + (contentWidth * frac).coerceAtLeast(28f), visualTop + 62f), 14f, 14f, paint)
                }
                val msg = if (isBangla) {
                    "সফল দিন: ${data.qualifyingDaysInRange} / 30 ($pctDays%)"
                } else {
                    "Qualifying days: ${data.qualifyingDaysInRange} / 30 ($pctDays%)"
                }
                canvas.drawText(msg, padX, visualTop + 106f, textPaint(c.textSecondary, 25f, tfMed))
            }
            else -> {
                drawMiniTower(canvas, padX, visualTop + 10f, contentWidth, data.towerFloors, isBangla, c, tfSemi, tfReg)
            }
        }

        // Bottom 3 metric tiles (strictly real stats)
        val tileTop = 626f
        val tileH = 132f
        val gap = 20f
        val thirdLabel: String
        val thirdValue: String
        if (showBlockedCount) {
            thirdLabel = if (isBangla) "আটকানো বিভ্রান্তি" else "Blocked"
            thirdValue = "${data.blockedAttempts}"
        } else {
            thirdLabel = if (data.mode == ShareCardMode.ALL_TIME) {
                if (isBangla) "সর্বোচ্চ ধারা" else "Best streak"
            } else {
                if (isBangla) "টাওয়ার তলা" else "Tower floors"
            }
            thirdValue = if (data.mode == ShareCardMode.ALL_TIME) {
                "${data.longestStreakDays}${t.unitDay}"
            } else {
                "${data.towerFloors}"
            }
        }

        val tiles = listOf(
            (if (isBangla) "সম্পন্ন সেশন" else "Sessions") to "${data.completedSessions}",
            (if (isBangla) "বর্তমান ধারা" else "Streak") to "${data.currentStreakDays}${t.unitDay}",
            thirdLabel to thirdValue,
        )
        val tileW = (contentWidth - gap * 2f) / 3f
        tiles.forEachIndexed { i, (label, value) ->
            val left = padX + i * (tileW + gap)
            paint.color = c.elevated
            canvas.drawRoundRect(RectF(left, tileTop, left + tileW, tileTop + tileH), 24f, 24f, paint)
            canvas.drawText(value, left + 22f, tileTop + 62f, textPaint(c.accent, 42f, tfBold))
            canvas.drawText(label, left + 22f, tileTop + 102f, textPaint(c.textSecondary, 21f, tfMed))
        }
    }

    private fun drawMiniBarChart(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        days: List<DailyFocusSummary>,
        t: com.shawon.focuslock.core.i18n.TimeStrings,
        c: CardColors,
        tfMed: Typeface,
    ) {
        if (days.isEmpty()) return
        val maxMs = (days.maxOfOrNull { it.totalFocusedMs } ?: 0L).coerceAtLeast(30 * 60_000L)
        val gap = 22f
        val barW = (width - gap * (days.size - 1)) / days.size
        val baseline = top + height - 30f
        val maxBarH = height - 42f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val labelPaint = textPaint(c.textMuted, 21f, tfMed).apply { textAlign = Paint.Align.CENTER }

        days.forEachIndexed { idx, d ->
            val x = left + idx * (barW + gap)
            val frac = (d.totalFocusedMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
            val barH = if (d.totalFocusedMs <= 0L) 10f else (maxBarH * frac).coerceAtLeast(18f)
            paint.color = when {
                d.totalFocusedMs <= 0L -> c.elevated
                d.goalMet -> c.success
                else -> c.accent
            }
            canvas.drawRoundRect(RectF(x, baseline - barH, x + barW, baseline), 12f, 12f, paint)
            val cal = TimeUtils.calendarFromDayKey(d.dayKey)
            val lbl = cal?.let { TimeUtils.dayShortLabel(TimeUtils.currentDayOfWeekIso(it.timeInMillis), t) } ?: ""
            labelPaint.color = if (idx == days.lastIndex) c.accent else c.textMuted
            canvas.drawText(lbl, x + barW / 2f, baseline + 28f, labelPaint)
        }
    }

    private fun drawMiniTower(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        floors: Int,
        isBangla: Boolean,
        c: CardColors,
        tfSemi: Typeface,
        tfReg: Typeface,
    ) {
        val visible = floors.coerceIn(0, 6)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val towerCenterX = left + 130f
        val baseY = top + 122f

        if (visible == 0) {
            paint.color = c.elevated
            canvas.drawRoundRect(RectF(towerCenterX - 96f, baseY - 22f, towerCenterX + 96f, baseY), 8f, 8f, paint)
        } else {
            for (lvl in 1..visible) {
                val frac = 1f - ((lvl - 1) * 0.11f)
                val w = 180f * frac
                val yBottom = baseY - (lvl - 1) * 19f
                paint.color = if (lvl == visible) c.accent else c.accentSoft
                canvas.drawRoundRect(RectF(towerCenterX - w / 2f, yBottom - 14f, towerCenterX + w / 2f, yBottom), 5f, 5f, paint)
            }
        }
        paint.color = c.stroke
        canvas.drawRoundRect(RectF(towerCenterX - 112f, baseY + 4f, towerCenterX + 112f, baseY + 10f), 4f, 4f, paint)

        val infoX = left + 278f
        canvas.drawText(
            if (isBangla) "ফোকাস টাওয়ার: $floors তলা" else "Focus Tower: $floors ${if (floors == 1) "floor" else "floors"}",
            infoX,
            top + 56f,
            textPaint(c.textPrimary, 30f, tfSemi),
        )
        canvas.drawText(
            if (isBangla) "প্রতিটি সফল দিনে ১টি নতুন তলা তৈরি হয়" else "Every qualifying focus day builds 1 floor",
            infoX,
            top + 96f,
            textPaint(c.textSecondary, 23f, tfReg),
        )
    }

    private fun drawBrandMark(canvas: Canvas, x: Float, y: Float, size: Float, c: CardColors) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val shield = Path().apply {
            moveTo(x + size * 0.50f, y + size * 0.06f)
            lineTo(x + size * 0.88f, y + size * 0.24f)
            lineTo(x + size * 0.88f, y + size * 0.50f)
            cubicTo(x + size * 0.88f, y + size * 0.74f, x + size * 0.70f, y + size * 0.89f, x + size * 0.50f, y + size * 0.95f)
            cubicTo(x + size * 0.30f, y + size * 0.89f, x + size * 0.12f, y + size * 0.74f, x + size * 0.12f, y + size * 0.50f)
            lineTo(x + size * 0.12f, y + size * 0.24f)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = c.accentSoft
        canvas.drawPath(shield, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size * 0.075f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.color = c.accent
        canvas.drawPath(shield, paint)

        val arcSize = size * 0.40f
        val arcRect = RectF(
            x + (size - arcSize) / 2f,
            y + size * 0.50f - arcSize / 2f,
            x + (size + arcSize) / 2f,
            y + size * 0.50f + arcSize / 2f,
        )
        paint.color = c.textPrimary
        paint.strokeWidth = size * 0.07f
        canvas.drawArc(arcRect, -55f, 290f, false, paint)

        paint.style = Paint.Style.FILL
        paint.color = c.accent
        canvas.drawCircle(x + size * 0.50f, y + size * 0.50f, size * 0.075f, paint)
    }

    private fun drawPill(
        canvas: Canvas,
        anchorX: Float,
        topY: Float,
        text: String,
        tf: Typeface,
        size: Float,
        fg: Int,
        bg: Int,
        alignRight: Boolean,
    ) {
        val tp = textPaint(fg, size, tf)
        val tw = tp.measureText(text)
        val w = tw + 44f
        val h = 48f
        val left = if (alignRight) anchorX - w else anchorX
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg }
        canvas.drawRoundRect(RectF(left, topY, left + w, topY + h), h / 2f, h / 2f, paint)
        val fm = tp.fontMetrics
        val baseline = topY + (h - fm.bottom - fm.top) / 2f
        canvas.drawText(text, left + 22f, baseline, tp)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        paint: TextPaint,
        align: Layout.Alignment,
        maxLines: Int,
    ) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(align)
            .setMaxLines(maxLines)
            .setLineSpacing(6f, 1.05f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun textPaint(color: Int, size: Float, tf: Typeface): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = size
            this.typeface = tf
        }
    }

    private fun loadFont(context: Context, resId: Int, fallbackStyle: Int): Typeface {
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
            ?: Typeface.defaultFromStyle(fallbackStyle)
    }

    private fun colorsFor(theme: ShareCardTheme): CardColors = when (theme) {
        ShareCardTheme.DARK_SAGE -> CardColors(
            bg = Color.parseColor("#FF101714"),
            card = Color.parseColor("#FF18211B"),
            elevated = Color.parseColor("#FF202B23"),
            stroke = Color.parseColor("#FF2A362E"),
            textPrimary = Color.parseColor("#FFF0F5F0"),
            textSecondary = Color.parseColor("#FFA0AEA3"),
            textMuted = Color.parseColor("#FF85968A"),
            accent = Color.parseColor("#FFA5D6AE"),
            accentSoft = Color.parseColor("#24A5D6AE"),
            success = Color.parseColor("#FF6DD394"),
        )
        ShareCardTheme.LIGHT_EDITORIAL -> CardColors(
            bg = Color.parseColor("#FFF5F7F3"),
            card = Color.parseColor("#FFFFFFFF"),
            elevated = Color.parseColor("#FFEDF2EC"),
            stroke = Color.parseColor("#FFDCE4DA"),
            textPrimary = Color.parseColor("#FF19251D"),
            textSecondary = Color.parseColor("#FF5D6C61"),
            textMuted = Color.parseColor("#FF7A8B7E"),
            accent = Color.parseColor("#FF315C40"),
            accentSoft = Color.parseColor("#1A315C40"),
            success = Color.parseColor("#FF237A4B"),
        )
        ShareCardTheme.CHARCOAL -> CardColors(
            bg = Color.parseColor("#FF080C0A"),
            card = Color.parseColor("#FF131815"),
            elevated = Color.parseColor("#FF1B221E"),
            stroke = Color.parseColor("#FF28322C"),
            textPrimary = Color.parseColor("#FFF4F7F4"),
            textSecondary = Color.parseColor("#FFA0AEA3"),
            textMuted = Color.parseColor("#FF7F8E84"),
            accent = Color.parseColor("#FFA5D6AE"),
            accentSoft = Color.parseColor("#24A5D6AE"),
            success = Color.parseColor("#FF6DD394"),
        )
    }

    fun buildCaption(data: ShareCardData, isBangla: Boolean): String {
        val t = AppStringsProvider.forBangla(isBangla).time
        val dur = TimeUtils.formatDurationMillisShort(data.focusedMs, t)
        return when (data.mode) {
            ShareCardMode.PROMO -> if (isBangla) {
                "FocusLock — সম্পূর্ণ ফ্রি, অ্যাড-ফ্রি ও অফলাইন অ্যান্ড্রয়েড অ্যাপ ব্লকার (বাংলা + English)।\nডাউনলোড: ${CommunityLinks.GITHUB_RELEASE_LATEST}\nকমিউনিটি: ${CommunityLinks.FACEBOOK_GROUP}\n#FocusLock"
            } else {
                "FocusLock — Free, ad-free & offline-first Android app blocker with Strict Mode & Uninstall Lock.\nDownload: ${CommunityLinks.GITHUB_RELEASE_LATEST}\nCommunity: ${CommunityLinks.FACEBOOK_GROUP}\n#FocusLock"
            }
            ShareCardMode.TODAY -> if (isBangla) {
                "আজকের ফোকাস সম্পন্ন: $dur (${data.completedSessions}টি সেশন, ${data.currentStreakDays}${t.unitDay} ধারা)!\nFocusLock (অফলাইন ও ফ্রি): ${CommunityLinks.GITHUB_RELEASE_LATEST}\n#FocusLock"
            } else {
                "Today's focus: $dur (${data.completedSessions} sessions, ${data.currentStreakDays}d streak) with FocusLock.\n${CommunityLinks.GITHUB_RELEASE_LATEST}\n#FocusLock"
            }
            ShareCardMode.WEEK -> if (isBangla) {
                "গত 7 দিনে $dur ফোকাস সম্পন্ন (${data.completedSessions}টি সেশন)!\nFocusLock: ${CommunityLinks.GITHUB_RELEASE_LATEST}\n#FocusLock"
            } else {
                "Last 7 days: $dur focused (${data.completedSessions} sessions) with FocusLock.\n${CommunityLinks.GITHUB_RELEASE_LATEST}\n#FocusLock"
            }
            ShareCardMode.MONTH -> if (isBangla) {
                "গত 30 দিনে $dur ফোকাস (${data.qualifyingDaysInRange} সফল দিন)!\nFocusLock: ${CommunityLinks.GITHUB_RELEASE_LATEST}\n#FocusLock"
            } else {
                "Last 30 days: $dur focused (${data.qualifyingDaysInRange} qualifying days) with FocusLock.\n${CommunityLinks.GITHUB_RELEASE_LATEST}\n#FocusLock"
            }
            ShareCardMode.ALL_TIME -> if (isBangla) {
                "FocusLock-এ সর্বমোট $dur ফোকাস ও ${data.towerFloors} তলা Focus Tower!\n${CommunityLinks.GITHUB_RELEASE_LATEST}\n#FocusLock"
            } else {
                "All-time FocusLock progress: $dur focused & ${data.towerFloors} Focus Tower floors!\n${CommunityLinks.GITHUB_RELEASE_LATEST}\n#FocusLock"
            }
        }
    }

    fun writeToCachePng(context: Context, bitmap: Bitmap): File {
        val dir = File(context.cacheDir, "shares").apply { mkdirs() }
        val file = File(dir, "focuslock_card.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }

    fun sharePng(context: Context, file: File, caption: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share FocusLock Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun saveToGallery(context: Context, bitmap: Bitmap): Boolean {
        return runCatching {
            val fileName = "FocusLock_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FocusLock")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

    fun copyCaption(context: Context, caption: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("FocusLock", caption))
    }
}
