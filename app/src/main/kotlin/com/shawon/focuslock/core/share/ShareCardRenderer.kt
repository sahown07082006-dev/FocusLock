package com.shawon.focuslock.core.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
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
import com.shawon.focuslock.core.i18n.TimeStrings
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
    val last30Days: List<DailyFocusSummary> = emptyList(),
) {
    val hasRealData: Boolean
        get() = mode == ShareCardMode.PROMO || focusedMs > 0L || completedSessions > 0
}

private data class CardColors(
    val outerBgTop: Int,
    val outerBgBottom: Int,
    val cardTop: Int,
    val cardBottom: Int,
    val statBox: Int,
    val pillBg: Int,
    val stroke: Int,
    val waveA: Int,
    val waveB: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accent: Int,
    val accentDeep: Int,
    val accentSoft: Int,
    val success: Int,
    val footerBg: Int,
    val footerText: Int,
    val footerAccent: Int,
    val badgeBg: Int,
    val badgeFg: Int,
    val padlockColor: Int,
    val towerWindow: Int,
)

private enum class MiniIcon { CHECK, CLOCK, BARS, TOWER, FLAME, SHIELD, GRID, GLOBE, BOLT }

object ShareCardRenderer {

    private const val WIDTH_PX = 1080
    private const val HEIGHT_PX = 1350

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
            ShareCardMode.WEEK -> if (isBangla) "গত 7 দিনের ফোকাস রিপোর্ট" else "Last 7 days report"
            ShareCardMode.MONTH -> if (isBangla) "গত 30 দিনের অভ্যাস" else "Last 30 days consistency"
            ShareCardMode.ALL_TIME -> if (isBangla) "সর্বমোট ফোকাস যাত্রা" else "All-time focus journey"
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
            last30Days = monthDays,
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
        val bmp = Bitmap.createBitmap(WIDTH_PX, HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val tfBold = loadFont(context, R.font.hind_siliguri_bold, Typeface.BOLD)
        val tfSemi = loadFont(context, R.font.hind_siliguri_semibold, Typeface.BOLD)
        val tfMed = loadFont(context, R.font.hind_siliguri_medium, Typeface.NORMAL)
        val tfReg = loadFont(context, R.font.hind_siliguri_regular, Typeface.NORMAL)
        val tfItalic = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        val t = AppStringsProvider.forBangla(isBangla).time

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Outer lush frame backdrop
        paint.shader = LinearGradient(
            0f, 0f, WIDTH_PX.toFloat(), HEIGHT_PX.toFloat(),
            c.outerBgTop, c.outerBgBottom, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, WIDTH_PX.toFloat(), HEIGHT_PX.toFloat(), paint)
        paint.shader = null

        // Subtle decorative corner foliage arcs in outer margin
        drawSoftLeaf(canvas, 18f, 18f, 130f, -35f, Color.argb(65, 255, 255, 255))
        drawSoftLeaf(canvas, WIDTH_PX - 110f, 10f, 150f, 25f, c.accentSoft)
        drawSoftLeaf(canvas, 28f, HEIGHT_PX - 40f, 160f, 18f, c.accentSoft)

        // Rounded inner poster card
        val cardRect = RectF(44f, 44f, WIDTH_PX - 44f, HEIGHT_PX - 44f)
        val cardPath = Path().apply { addRoundRect(cardRect, 50f, 50f, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(cardPath)

        // Card gradient surface
        paint.shader = LinearGradient(
            0f, cardRect.top, WIDTH_PX.toFloat(), cardRect.bottom,
            c.cardTop, c.cardBottom, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(cardRect, paint)
        paint.shader = null

        // Radial glow behind right hero visual
        paint.shader = RadialGradient(
            805f, 420f, 340f,
            c.accentSoft, Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(805f, 420f, 340f, paint)
        paint.shader = null

        // Organic layered emerald waves behind middle section
        val wave1 = Path().apply {
            moveTo(0f, 650f)
            cubicTo(280f, 560f, 620f, 700f, WIDTH_PX.toFloat(), 540f)
            lineTo(WIDTH_PX.toFloat(), HEIGHT_PX.toFloat())
            lineTo(0f, HEIGHT_PX.toFloat())
            close()
        }
        paint.color = c.waveA
        canvas.drawPath(wave1, paint)

        val wave2 = Path().apply {
            moveTo(0f, 740f)
            cubicTo(340f, 660f, 700f, 800f, WIDTH_PX.toFloat(), 660f)
            lineTo(WIDTH_PX.toFloat(), HEIGHT_PX.toFloat())
            lineTo(0f, HEIGHT_PX.toFloat())
            close()
        }
        paint.color = c.waveB
        canvas.drawPath(wave2, paint)

        val padX = 94f
        val contentRight = WIDTH_PX - padX
        val contentWidth = contentRight - padX

        // Header
        drawBrandMark(canvas, padX, 102f, 76f, c)
        canvas.drawText("FocusLock", padX + 98f, 140f, textPaint(c.textPrimary, 46f, tfBold))
        canvas.drawText(
            if (data.mode == ShareCardMode.PROMO) "Android 8.0+ • Offline" else data.dateRangeLabel,
            padX + 98f,
            174f,
            textPaint(c.textMuted, 24f, tfMed),
        )

        val badgeText = when (data.mode) {
            ShareCardMode.PROMO -> if (isBangla) "ফোকাস মোড" else "FOCUS MODE"
            ShareCardMode.TODAY -> if (isBangla) "আজকের রিপোর্ট" else "TODAY"
            ShareCardMode.WEEK -> if (isBangla) "7 দিনের রিপোর্ট" else "7 DAYS"
            ShareCardMode.MONTH -> if (isBangla) "30 দিনের রিপোর্ট" else "30 DAYS"
            ShareCardMode.ALL_TIME -> if (isBangla) "ফোকাস টাওয়ার" else "ALL TIME"
        }
        drawBadgePill(canvas, contentRight, 114f, badgeText, tfSemi, 23f, c.badgeFg, c.badgeBg)

        paint.color = c.stroke
        paint.strokeWidth = 2f
        canvas.drawLine(padX, 212f, contentRight, 212f, paint)

        // Hero Section (purpose-driven left text + right visual)
        if (data.mode == ShareCardMode.PROMO) {
            drawPromoHero(canvas, padX, isBangla, c, tfBold, tfReg)
        } else {
            drawProgressHero(canvas, padX, data, isBangla, t, c, tfBold, tfSemi, tfMed, tfReg)
        }

        // 3-Column Translucent Stat Card
        drawThreeColumnStats(canvas, padX, contentWidth, 650f, 260f, data, isBangla, showBlockedCount, t, c, tfBold, tfMed)

        // Lower Strip: 3 feature/context pills (or optional personal note on progress cards)
        val noteClean = customNote.trim().take(68)
        if (data.mode == ShareCardMode.PROMO) {
            val pills = if (isBangla) {
                listOf(
                    Triple(MiniIcon.GRID, "কাস্টম ব্লক", "নিয়ম ও রুটিন"),
                    Triple(MiniIcon.GLOBE, "বাংলা + English", "ভাষা সাপোর্ট"),
                    Triple(MiniIcon.BOLT, "দ্রুত ও হালকা", "ফ্রি ও ওপেন সোর্স"),
                )
            } else {
                listOf(
                    Triple(MiniIcon.GRID, "Custom Rules", "Allow & Blocklist"),
                    Triple(MiniIcon.GLOBE, "English + বাংলা", "Full bilingual UI"),
                    Triple(MiniIcon.BOLT, "Fast & Light", "Zero ads, GPL-3.0"),
                )
            }
            drawBottomPills(canvas, padX, contentWidth, 954f, 118f, pills, c, tfSemi, tfReg)
        } else if (noteClean.isNotEmpty()) {
            val noteRect = RectF(padX, 956f, contentRight, 1068f)
            paint.color = c.pillBg
            canvas.drawRoundRect(noteRect, 28f, 28f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            paint.color = c.stroke
            canvas.drawRoundRect(noteRect, 28f, 28f, paint)
            paint.style = Paint.Style.FILL
            drawWrappedText(
                canvas = canvas,
                text = "\"$noteClean\"",
                x = padX + 34f,
                y = 986f,
                width = (contentWidth - 68f).toInt(),
                paint = textPaint(c.textPrimary, 29f, tfMed),
                align = Layout.Alignment.ALIGN_CENTER,
                maxLines = 2,
            )
        } else {
            val metaPills = listOf(
                Triple(MiniIcon.SHIELD, if (isBangla) "100% অফলাইন" else "100% Offline", if (isBangla) "কোনো ট্র্যাকিং নেই" else "No telemetry"),
                Triple(MiniIcon.GLOBE, if (isBangla) "বাংলা + English" else "English + বাংলা", if (isBangla) "ফ্রি ও ওপেন সোর্স" else "Free & GPL-3.0"),
                Triple(MiniIcon.FLAME, "${data.currentStreakDays}${t.unitDay} ${if (isBangla) "ধারা" else "Streak"}", if (isBangla) "লক্ষ্য ${data.dailyGoalMinutes}${t.unitMin}" else "Goal ${data.dailyGoalMinutes}${t.unitMin}"),
            )
            drawBottomPills(canvas, padX, contentWidth, 954f, 118f, metaPills, c, tfSemi, tfReg)
        }

        // Anchored curved deep-forest footer banner
        val footerTop = 1138f
        val footerPath = Path().apply {
            moveTo(0f, footerTop + 26f)
            cubicTo(220f, footerTop - 32f, 840f, footerTop + 42f, WIDTH_PX.toFloat(), footerTop - 16f)
            lineTo(WIDTH_PX.toFloat(), HEIGHT_PX.toFloat())
            lineTo(0f, HEIGHT_PX.toFloat())
            close()
        }
        paint.color = c.footerBg
        canvas.drawPath(footerPath, paint)

        // Subtle footer corner leaves
        drawSoftLeaf(canvas, 70f, 1285f, 92f, -20f, Color.argb(42, 165, 214, 174))
        drawSoftLeaf(canvas, 985f, 1280f, 110f, -155f, Color.argb(42, 165, 214, 174))

        // GitHub mark + repo URL
        drawGitHubDotIcon(canvas, padX + 28f, 1218f, 24f, c.footerText, c.footerBg)
        canvas.drawText(
            CommunityLinks.GITHUB_DISPLAY,
            padX + 68f,
            1228f,
            textPaint(c.footerText, 24f, tfSemi),
        )

        // Footer divider
        paint.color = Color.argb(75, 255, 255, 255)
        paint.strokeWidth = 2f
        canvas.drawLine(704f, 1190f, 704f, 1252f, paint)

        // Stay Focused sign-off + small heart
        val signPaint = textPaint(c.footerAccent, 33f, tfItalic)
        canvas.drawText("Stay Focused...", 734f, 1226f, signPaint)
        paint.color = c.footerAccent
        paint.strokeWidth = 2.5f
        canvas.drawLine(734f, 1242f, 938f, 1236f, paint)
        drawMiniHeart(canvas, 956f, 1206f, 16f, c.footerAccent)

        canvas.restore()

        // Outer subtle card border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = c.stroke
        canvas.drawRoundRect(cardRect, 50f, 50f, paint)

        return bmp
    }

    private fun drawPromoHero(
        canvas: Canvas,
        padX: Float,
        isBangla: Boolean,
        c: CardColors,
        tfBold: Typeface,
        tfReg: Typeface,
    ) {
        drawWrappedText(
            canvas = canvas,
            text = if (isBangla) "নিজের সময়\nনিজের হাতে নিন!" else "Take back\nyour time!",
            x = padX,
            y = 266f,
            width = 500,
            paint = textPaint(c.textPrimary, if (isBangla) 64f else 72f, tfBold),
            align = Layout.Alignment.ALIGN_NORMAL,
            maxLines = 2,
        )
        drawWrappedText(
            canvas = canvas,
            text = if (isBangla) {
                "পড়াশোনা ও কাজের সময় অপ্রয়োজনীয় অ্যাপ ব্লক করার জন্য শান্ত, নিরাপদ ও সম্পূর্ণ অফলাইন ফোকাস গার্ড।"
            } else {
                "A calm, strict Android app blocker for deep study & work — private, ad-free, and 100% offline."
            },
            x = padX,
            y = 468f,
            width = 496,
            paint = textPaint(c.textSecondary, 27f, tfReg),
            align = Layout.Alignment.ALIGN_NORMAL,
            maxLines = 3,
        )
        drawHeroShieldLock(canvas, 818f, 424f, c)
    }

    private fun drawProgressHero(
        canvas: Canvas,
        padX: Float,
        data: ShareCardData,
        isBangla: Boolean,
        t: TimeStrings,
        c: CardColors,
        tfBold: Typeface,
        tfSemi: Typeface,
        tfMed: Typeface,
        tfReg: Typeface,
    ) {
        val overline = when (data.mode) {
            ShareCardMode.TODAY -> if (isBangla) "আজকের মোট ফোকাস" else "FOCUSED TODAY"
            ShareCardMode.WEEK -> if (isBangla) "সাপ্তাহিক মোট ফোকাস" else "WEEKLY FOCUS"
            ShareCardMode.MONTH -> if (isBangla) "মাসিক মোট ফোকাস" else "MONTHLY FOCUS"
            else -> if (isBangla) "সর্বমোট ফোকাস সময়" else "ALL-TIME FOCUS"
        }
        canvas.drawText(overline, padX, 312f, textPaint(c.accentDeep, 26f, tfSemi))

        val heroValue = TimeUtils.formatDurationMillisShort(data.focusedMs, t)
        drawFittedText(canvas, heroValue, padX, 426f, 500f, c.textPrimary, 98f, 56f, tfBold)

        val subLine = when (data.mode) {
            ShareCardMode.TODAY -> {
                val pct = ((data.focusedMs.toFloat() / (data.dailyGoalMinutes * 60_000f)) * 100f).toInt().coerceIn(0, 100)
                if (isBangla) "দৈনিক লক্ষ্যের $pct% সম্পন্ন (${data.dailyGoalMinutes}${t.unitMin})" else "$pct% of ${data.dailyGoalMinutes}${t.unitMin} daily goal"
            }
            ShareCardMode.WEEK -> if (isBangla) "সফল দিন: ${data.qualifyingDaysInRange} / 7 • ধারা ${data.currentStreakDays}${t.unitDay}" else "${data.qualifyingDaysInRange}/7 goal days • ${data.currentStreakDays}d streak"
            ShareCardMode.MONTH -> if (isBangla) "সফল দিন: ${data.qualifyingDaysInRange} / 30 • গড় ${TimeUtils.formatDurationMillisShort(data.avgSessionMs, t)}" else "${data.qualifyingDaysInRange}/30 goal days • avg ${TimeUtils.formatDurationMillisShort(data.avgSessionMs, t)}"
            else -> if (isBangla) "প্রতিটি সফল দিনে ১টি নতুন তলা তৈরি হয়" else "Every qualifying focus day adds 1 floor"
        }
        drawWrappedText(
            canvas = canvas,
            text = subLine,
            x = padX,
            y = 468f,
            width = 496,
            paint = textPaint(c.textSecondary, 26f, tfMed),
            align = Layout.Alignment.ALIGN_NORMAL,
            maxLines = 2,
        )

        // Right purpose-built vector visualization
        when (data.mode) {
            ShareCardMode.TODAY -> {
                val frac = (data.focusedMs.toFloat() / (data.dailyGoalMinutes * 60_000f)).coerceIn(0f, 1f)
                drawHeroGoalRing(canvas, 816f, 424f, 134f, frac, isBangla, c, tfBold, tfMed)
            }
            ShareCardMode.WEEK -> {
                drawHeroWeekBars(canvas, 650f, 304f, 336f, 240f, data.last7Days, t, c, tfMed)
            }
            ShareCardMode.MONTH -> {
                drawHeroMonthGrid(canvas, 656f, 294f, 326f, 260f, data.last30Days, c)
            }
            else -> {
                drawHeroFocusTower(canvas, 816f, 558f, data.towerFloors, isBangla, c, tfBold, tfReg)
            }
        }
    }

    private fun drawThreeColumnStats(
        canvas: Canvas,
        padX: Float,
        contentWidth: Float,
        top: Float,
        height: Float,
        data: ShareCardData,
        isBangla: Boolean,
        showBlockedCount: Boolean,
        t: TimeStrings,
        c: CardColors,
        tfBold: Typeface,
        tfMed: Typeface,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(padX, top, padX + contentWidth, top + height)
        paint.color = c.statBox
        canvas.drawRoundRect(rect, 34f, 34f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.8f
        paint.color = c.stroke
        canvas.drawRoundRect(rect, 34f, 34f, paint)
        paint.style = Paint.Style.FILL

        val cols: List<Triple<MiniIcon, String, String>> = when (data.mode) {
            ShareCardMode.PROMO -> if (isBangla) {
                listOf(
                    Triple(MiniIcon.CHECK, "100%", "অফলাইন ও\nসম্পূর্ণ নিরাপদ"),
                    Triple(MiniIcon.SHIELD, "0", "বিজ্ঞাপন বা\nডেটা ট্র্যাকিং"),
                    Triple(MiniIcon.CLOCK, "72h", "সর্বোচ্চ ফোকাস\nলক সময়"),
                )
            } else {
                listOf(
                    Triple(MiniIcon.CHECK, "100%", "Offline &\nprivate"),
                    Triple(MiniIcon.SHIELD, "0", "Ads or\ntracking"),
                    Triple(MiniIcon.CLOCK, "72h", "Max focus\nsession lock"),
                )
            }
            ShareCardMode.TODAY -> {
                val pct = ((data.focusedMs.toFloat() / (data.dailyGoalMinutes * 60_000f)) * 100f).toInt().coerceIn(0, 100)
                val third = if (showBlockedCount) {
                    Triple(MiniIcon.SHIELD, "${data.blockedAttempts}", if (isBangla) "বিভ্রান্তি\nআটকানো" else "Blocked\nattempts")
                } else {
                    Triple(MiniIcon.FLAME, "${data.currentStreakDays}${t.unitDay}", if (isBangla) "বর্তমান\nধারা" else "Current\nstreak")
                }
                listOf(
                    Triple(MiniIcon.CHECK, "${data.completedSessions}", if (isBangla) "সম্পন্ন\nসেশন" else "Completed\nsessions"),
                    Triple(MiniIcon.CLOCK, "$pct%", if (isBangla) "দৈনিক\nলক্ষ্য পূরণ" else "Daily goal\nprogress"),
                    third,
                )
            }
            ShareCardMode.WEEK -> listOf(
                Triple(MiniIcon.CHECK, "${data.completedSessions}", if (isBangla) "সম্পন্ন\nসেশন" else "Completed\nsessions"),
                Triple(MiniIcon.BARS, "${data.qualifyingDaysInRange}/7", if (isBangla) "সফল\nদিন" else "Goal\ndays"),
                if (showBlockedCount) {
                    Triple(MiniIcon.SHIELD, "${data.blockedAttempts}", if (isBangla) "বিভ্রান্তি\nআটকানো" else "Blocked\nattempts")
                } else {
                    Triple(MiniIcon.FLAME, "${data.currentStreakDays}${t.unitDay}", if (isBangla) "বর্তমান\nধারা" else "Current\nstreak")
                },
            )
            ShareCardMode.MONTH -> listOf(
                Triple(MiniIcon.BARS, "${data.qualifyingDaysInRange}/30", if (isBangla) "সফল\nদিন" else "Goal\ndays"),
                Triple(MiniIcon.CHECK, "${data.completedSessions}", if (isBangla) "সম্পন্ন\nসেশন" else "Completed\nsessions"),
                Triple(MiniIcon.CLOCK, TimeUtils.formatDurationMillisShort(data.avgSessionMs, t), if (isBangla) "গড় সেশন\nদৈর্ঘ্য" else "Avg session\nlength"),
            )
            ShareCardMode.ALL_TIME -> listOf(
                Triple(MiniIcon.TOWER, "${data.towerFloors}", if (isBangla) "ফোকাস\nটাওয়ার তলা" else "Tower\nfloors"),
                Triple(MiniIcon.FLAME, "${data.longestStreakDays}${t.unitDay}", if (isBangla) "সর্বোচ্চ\nধারা" else "Longest\nstreak"),
                if (showBlockedCount) {
                    Triple(MiniIcon.SHIELD, "${data.blockedAttempts}", if (isBangla) "বিভ্রান্তি\nআটকানো" else "Blocked\nattempts")
                } else {
                    Triple(MiniIcon.CHECK, "${data.completedSessions}", if (isBangla) "মোট সম্পন্ন\nসেশন" else "Completed\nsessions")
                },
            )
        }

        val colW = contentWidth / 3f
        cols.forEachIndexed { idx, (icon, value, label) ->
            val cx = padX + idx * colW + colW / 2f
            if (idx > 0) {
                paint.color = c.stroke
                paint.strokeWidth = 2f
                canvas.drawLine(padX + idx * colW, top + 40f, padX + idx * colW, top + height - 40f, paint)
            }
            // Small icon inside soft circle
            paint.color = c.accentSoft
            canvas.drawCircle(cx, top + 58f, 30f, paint)
            drawMiniIcon(canvas, icon, cx, top + 58f, 18f, c.accentDeep)

            // Big metric value
            val vp = textPaint(c.textPrimary, if (value.length > 5) 44f else 54f, tfBold).apply {
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(value, cx, top + 148f, vp)

            // Centered 2-line label
            drawWrappedText(
                canvas = canvas,
                text = label,
                x = padX + idx * colW + 12f,
                y = top + 168f,
                width = (colW - 24f).toInt(),
                paint = textPaint(c.textSecondary, 22f, tfMed),
                align = Layout.Alignment.ALIGN_CENTER,
                maxLines = 2,
            )
        }
    }

    private fun drawBottomPills(
        canvas: Canvas,
        padX: Float,
        contentWidth: Float,
        top: Float,
        height: Float,
        pills: List<Triple<MiniIcon, String, String>>,
        c: CardColors,
        tfSemi: Typeface,
        tfReg: Typeface,
    ) {
        val gap = 18f
        val pillW = (contentWidth - gap * 2f) / 3f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        pills.forEachIndexed { i, (icon, title, sub) ->
            val left = padX + i * (pillW + gap)
            val rect = RectF(left, top, left + pillW, top + height)
            paint.color = c.pillBg
            canvas.drawRoundRect(rect, 26f, 26f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.4f
            paint.color = c.stroke
            canvas.drawRoundRect(rect, 26f, 26f, paint)
            paint.style = Paint.Style.FILL

            val textMaxW = pillW - 88f
            drawMiniIcon(canvas, icon, left + 38f, top + height / 2f, 19f, c.accentDeep)
            drawFittedText(canvas, title, left + 70f, top + 52f, textMaxW, c.textPrimary, 21f, 14.5f, tfSemi)
            drawFittedText(canvas, sub, left + 70f, top + 82f, textMaxW, c.textSecondary, 18f, 13f, tfReg)
        }
    }

    private fun drawHeroShieldLock(canvas: Canvas, cx: Float, cy: Float, c: CardColors) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Concentric faint rings
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = c.accentSoft
        canvas.drawCircle(cx, cy, 152f, paint)
        paint.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, 124f, paint)

        // Two clean flat leaves
        drawSoftLeaf(canvas, cx - 108f, cy + 72f, 88f, -55f, c.accent)
        drawSoftLeaf(canvas, cx + 108f, cy + 72f, 88f, -125f, c.accentDeep)

        // Main shield
        val w = 188f
        val h = 216f
        val shield = Path().apply {
            moveTo(cx, cy - h / 2f)
            lineTo(cx + w / 2f, cy - h * 0.28f)
            lineTo(cx + w / 2f, cy + h * 0.06f)
            cubicTo(cx + w / 2f, cy + h * 0.34f, cx + w * 0.26f, cy + h * 0.45f, cx, cy + h / 2f)
            cubicTo(cx - w * 0.26f, cy + h * 0.45f, cx - w / 2f, cy + h * 0.34f, cx - w / 2f, cy + h * 0.06f)
            lineTo(cx - w / 2f, cy - h * 0.28f)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(cx, cy - h / 2f, cx, cy + h / 2f, c.accent, c.accentDeep, Shader.TileMode.CLAMP)
        canvas.drawPath(shield, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 7f
        paint.color = Color.argb(180, 255, 255, 255)
        canvas.drawPath(shield, paint)

        // Crisp high-contrast padlock inside
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 10f
        paint.color = c.padlockColor
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(RectF(cx - 24f, cy - 52f, cx + 24f, cy + 2f), 180f, 180f, false, paint)
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(cx - 38f, cy - 22f, cx + 38f, cy + 40f), 14f, 14f, paint)
        paint.color = c.accentDeep
        canvas.drawCircle(cx, cy + 4f, 9f, paint)
        canvas.drawRect(cx - 4f, cy + 8f, cx + 4f, cy + 25f, paint)
    }

    private fun drawHeroGoalRing(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        progress: Float,
        isBangla: Boolean,
        c: CardColors,
        tfBold: Typeface,
        tfMed: Typeface,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
        }
        val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        paint.color = c.stroke
        canvas.drawArc(oval, 0f, 360f, false, paint)

        paint.color = if (progress >= 1f) c.success else c.accent
        val sweep = (progress * 360f).coerceAtLeast(if (progress > 0f) 10f else 0f)
        if (sweep > 0f) canvas.drawArc(oval, -90f, sweep, false, paint)

        val pct = (progress * 100f).toInt().coerceIn(0, 100)
        val vp = textPaint(c.textPrimary, 56f, tfBold).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText("$pct%", cx, cy + 12f, vp)
        val lp = textPaint(c.textMuted, 22f, tfMed).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(if (isBangla) "দৈনিক লক্ষ্য" else "Daily goal", cx, cy + 46f, lp)
    }

    private fun drawHeroWeekBars(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        days: List<DailyFocusSummary>,
        t: TimeStrings,
        c: CardColors,
        tfMed: Typeface,
    ) {
        if (days.isEmpty()) return
        val maxMs = (days.maxOfOrNull { it.totalFocusedMs } ?: 0L).coerceAtLeast(30 * 60_000L)
        val gap = 14f
        val barW = (width - gap * (days.size - 1)) / days.size
        val baseY = top + height - 34f
        val maxH = height - 52f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val lblP = textPaint(c.textMuted, 20f, tfMed).apply { textAlign = Paint.Align.CENTER }

        days.forEachIndexed { idx, d ->
            val x = left + idx * (barW + gap)
            val frac = (d.totalFocusedMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
            val h = if (d.totalFocusedMs <= 0L) 14f else (maxH * frac).coerceAtLeast(24f)
            paint.color = when {
                d.totalFocusedMs <= 0L -> c.stroke
                d.goalMet -> c.success
                else -> c.accent
            }
            canvas.drawRoundRect(RectF(x, baseY - h, x + barW, baseY), 12f, 12f, paint)
            val cal = TimeUtils.calendarFromDayKey(d.dayKey)
            val lbl = cal?.let { TimeUtils.dayShortLabel(TimeUtils.currentDayOfWeekIso(it.timeInMillis), t) } ?: ""
            lblP.color = if (idx == days.lastIndex) c.accentDeep else c.textMuted
            canvas.drawText(lbl, x + barW / 2f, baseY + 30f, lblP)
        }
    }

    private fun drawHeroMonthGrid(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        days: List<DailyFocusSummary>,
        c: CardColors,
    ) {
        val cols = 6
        val rows = 5
        val gap = 10f
        val cell = minOf((width - gap * (cols - 1)) / cols, (height - gap * (rows - 1)) / rows)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val padded = List(30) { idx -> days.getOrNull(idx) }
        padded.forEachIndexed { i, day ->
            val r = i / cols
            val col = i % cols
            val x = left + col * (cell + gap)
            val y = top + r * (cell + gap)
            paint.color = when {
                day == null || day.totalFocusedMs <= 0L -> c.stroke
                day.goalMet -> c.success
                else -> c.accent
            }
            canvas.drawRoundRect(RectF(x, y, x + cell, y + cell), 10f, 10f, paint)
        }
    }

    private fun drawHeroFocusTower(
        canvas: Canvas,
        cx: Float,
        baseY: Float,
        floors: Int,
        isBangla: Boolean,
        c: CardColors,
        tfBold: Typeface,
        tfReg: Typeface,
    ) {
        val visible = floors.coerceIn(0, 8)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (visible == 0) {
            paint.color = c.stroke
            canvas.drawRoundRect(RectF(cx - 110f, baseY - 26f, cx + 110f, baseY), 8f, 8f, paint)
        } else {
            for (lvl in 1..visible) {
                val frac = 1f - ((lvl - 1) * 0.085f)
                val w = 224f * frac
                val yB = baseY - (lvl - 1) * 28f
                val isTop = lvl == visible
                paint.color = if (isTop) c.accentDeep else c.accent
                canvas.drawRoundRect(RectF(cx - w / 2f, yB - 21f, cx + w / 2f, yB), 7f, 7f, paint)
                if (!isTop) {
                    paint.color = c.towerWindow
                    for (k in -1..1) {
                        canvas.drawRoundRect(RectF(cx + k * 28f - 6f, yB - 13f, cx + k * 28f + 6f, yB - 8f), 2f, 2f, paint)
                    }
                }
            }
        }
        paint.color = c.accentDeep
        canvas.drawRoundRect(RectF(cx - 132f, baseY + 6f, cx + 132f, baseY + 14f), 4f, 4f, paint)
        val lp = textPaint(c.textPrimary, 26f, tfBold).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(
            if (isBangla) "$floors তলা" else "$floors ${if (floors == 1) "floor" else "floors"}",
            cx,
            baseY + 46f,
            lp,
        )
    }

    private fun drawSoftLeaf(canvas: Canvas, x: Float, y: Float, size: Float, deg: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val p = Path().apply {
            moveTo(0f, 0f)
            cubicTo(size * 0.25f, -size * 0.65f, size * 0.85f, -size * 0.65f, size, 0f)
            cubicTo(size * 0.85f, size * 0.35f, size * 0.25f, size * 0.35f, 0f, 0f)
            close()
        }
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(deg)
        canvas.drawPath(p, paint)
        canvas.restore()
    }

    private fun drawMiniIcon(canvas: Canvas, icon: MiniIcon, cx: Float, cy: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        when (icon) {
            MiniIcon.CHECK -> {
                val path = Path().apply {
                    moveTo(cx - r * 0.55f, cy + r * 0.05f)
                    lineTo(cx - r * 0.12f, cy + r * 0.50f)
                    lineTo(cx + r * 0.62f, cy - r * 0.42f)
                }
                canvas.drawPath(path, p)
            }
            MiniIcon.CLOCK -> {
                canvas.drawCircle(cx, cy, r * 0.82f, p)
                canvas.drawLine(cx, cy, cx, cy - r * 0.45f, p)
                canvas.drawLine(cx, cy, cx + r * 0.38f, cy + r * 0.18f, p)
            }
            MiniIcon.BARS -> {
                canvas.drawLine(cx - r * 0.5f, cy + r * 0.65f, cx - r * 0.5f, cy + r * 0.05f, p)
                canvas.drawLine(cx, cy + r * 0.65f, cx, cy - r * 0.65f, p)
                canvas.drawLine(cx + r * 0.5f, cy + r * 0.65f, cx + r * 0.5f, cy - r * 0.25f, p)
            }
            MiniIcon.SHIELD -> {
                val path = Path().apply {
                    moveTo(cx, cy - r * 0.85f)
                    lineTo(cx + r * 0.72f, cy - r * 0.45f)
                    lineTo(cx + r * 0.72f, cy + r * 0.1f)
                    cubicTo(cx + r * 0.72f, cy + r * 0.58f, cx, cy + r * 0.88f, cx, cy + r * 0.88f)
                    cubicTo(cx, cy + r * 0.88f, cx - r * 0.72f, cy + r * 0.58f, cx - r * 0.72f, cy + r * 0.1f)
                    lineTo(cx - r * 0.72f, cy - r * 0.45f)
                    close()
                }
                canvas.drawPath(path, p)
            }
            MiniIcon.TOWER -> {
                canvas.drawLine(cx - r * 0.75f, cy + r * 0.75f, cx + r * 0.75f, cy + r * 0.75f, p)
                canvas.drawRect(cx - r * 0.55f, cy + r * 0.15f, cx + r * 0.55f, cy + r * 0.75f, p)
                canvas.drawRect(cx - r * 0.35f, cy - r * 0.45f, cx + r * 0.35f, cy + r * 0.15f, p)
                canvas.drawLine(cx, cy - r * 0.85f, cx, cy - r * 0.45f, p)
            }
            MiniIcon.FLAME -> {
                val path = Path().apply {
                    moveTo(cx, cy - r * 0.85f)
                    cubicTo(cx + r * 0.85f, cy - r * 0.05f, cx + r * 0.72f, cy + r * 0.82f, cx, cy + r * 0.82f)
                    cubicTo(cx - r * 0.72f, cy + r * 0.82f, cx - r * 0.85f, cy - r * 0.05f, cx, cy - r * 0.85f)
                    close()
                }
                canvas.drawPath(path, p)
            }
            MiniIcon.GRID -> {
                val s = r * 0.36f
                canvas.drawRoundRect(RectF(cx - r * 0.7f, cy - r * 0.7f, cx - r * 0.7f + s * 1.5f, cy - r * 0.7f + s * 1.5f), 3f, 3f, p)
                canvas.drawRoundRect(RectF(cx + r * 0.16f, cy - r * 0.7f, cx + r * 0.7f, cy - r * 0.7f + s * 1.5f), 3f, 3f, p)
                canvas.drawRoundRect(RectF(cx - r * 0.7f, cy + r * 0.16f, cx - r * 0.7f + s * 1.5f, cy + r * 0.7f), 3f, 3f, p)
                canvas.drawRoundRect(RectF(cx + r * 0.16f, cy + r * 0.16f, cx + r * 0.7f, cy + r * 0.7f), 3f, 3f, p)
            }
            MiniIcon.GLOBE -> {
                canvas.drawCircle(cx, cy, r * 0.80f, p)
                canvas.drawLine(cx - r * 0.80f, cy, cx + r * 0.80f, cy, p)
                canvas.drawOval(RectF(cx - r * 0.38f, cy - r * 0.80f, cx + r * 0.38f, cy + r * 0.80f), p)
            }
            MiniIcon.BOLT -> {
                val path = Path().apply {
                    moveTo(cx + r * 0.1f, cy - r * 0.85f)
                    lineTo(cx - r * 0.55f, cy + r * 0.08f)
                    lineTo(cx + r * 0.05f, cy + r * 0.08f)
                    lineTo(cx - r * 0.1f, cy + r * 0.85f)
                    lineTo(cx + r * 0.55f, cy - r * 0.08f)
                    lineTo(cx - r * 0.05f, cy - r * 0.08f)
                    close()
                }
                p.style = Paint.Style.FILL
                canvas.drawPath(path, p)
            }
        }
    }

    private fun drawGitHubDotIcon(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, holeColor: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawCircle(cx, cy, r, p)
        p.color = holeColor
        canvas.drawCircle(cx, cy + 2f, r * 0.44f, p)
        canvas.drawCircle(cx - r * 0.25f, cy - r * 0.32f, r * 0.16f, p)
        canvas.drawCircle(cx + r * 0.25f, cy - r * 0.32f, r * 0.16f, p)
    }

    private fun drawMiniHeart(canvas: Canvas, cx: Float, cy: Float, size: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path().apply {
            moveTo(cx, cy + size * 0.72f)
            cubicTo(cx - size * 1.1f, cy + size * 0.05f, cx - size * 0.9f, cy - size * 0.75f, cx, cy - size * 0.18f)
            cubicTo(cx + size * 0.9f, cy - size * 0.75f, cx + size * 1.1f, cy + size * 0.05f, cx, cy + size * 0.72f)
            close()
        }
        canvas.drawPath(path, p)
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
        paint.color = c.badgeBg
        canvas.drawPath(shield, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size * 0.08f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.color = c.accentDeep
        canvas.drawPath(shield, paint)

        val arcSize = size * 0.40f
        val arcRect = RectF(
            x + (size - arcSize) / 2f,
            y + size * 0.50f - arcSize / 2f,
            x + (size + arcSize) / 2f,
            y + size * 0.50f + arcSize / 2f,
        )
        paint.color = c.textPrimary
        paint.strokeWidth = size * 0.075f
        canvas.drawArc(arcRect, -55f, 290f, false, paint)

        paint.style = Paint.Style.FILL
        paint.color = c.accentDeep
        canvas.drawCircle(x + size * 0.50f, y + size * 0.50f, size * 0.078f, paint)
    }

    private fun drawBadgePill(
        canvas: Canvas,
        rightX: Float,
        topY: Float,
        text: String,
        tf: Typeface,
        size: Float,
        fg: Int,
        bg: Int,
    ) {
        val tp = textPaint(fg, size, tf)
        val tw = tp.measureText(text)
        val w = tw + 82f
        val h = 54f
        val left = rightX - w
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg }
        canvas.drawRoundRect(RectF(left, topY, rightX, topY + h), h / 2f, h / 2f, paint)
        drawMiniIcon(canvas, MiniIcon.SHIELD, left + 30f, topY + h / 2f, 12f, fg)
        val fm = tp.fontMetrics
        val baseline = topY + (h - fm.bottom - fm.top) / 2f
        canvas.drawText(text, left + 52f, baseline, tp)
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
            .setLineSpacing(4f, 1.02f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        x: Float,
        baselineY: Float,
        maxWidth: Float,
        color: Int,
        startSize: Float,
        minSize: Float,
        tf: Typeface,
    ) {
        var size = startSize
        val tp = textPaint(color, size, tf)
        while (size > minSize && tp.measureText(text) > maxWidth) {
            size -= 1.5f
            tp.textSize = size
        }
        canvas.drawText(text, x, baselineY, tp)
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
        ShareCardTheme.LIGHT_EDITORIAL -> CardColors(
            outerBgTop = Color.parseColor("#FF74C655"),
            outerBgBottom = Color.parseColor("#FF2D7A3E"),
            cardTop = Color.parseColor("#FFF8FDF7"),
            cardBottom = Color.parseColor("#FFE4F5DF"),
            statBox = Color.parseColor("#CCE3F4DD"),
            pillBg = Color.parseColor("#DDF0F9EB"),
            stroke = Color.parseColor("#FFC4E1BE"),
            waveA = Color.parseColor("#559CE085"),
            waveB = Color.parseColor("#4470C75E"),
            textPrimary = Color.parseColor("#FF0F2B1A"),
            textSecondary = Color.parseColor("#FF3B5A45"),
            textMuted = Color.parseColor("#FF5B7562"),
            accent = Color.parseColor("#FF59BD55"),
            accentDeep = Color.parseColor("#FF1D6B35"),
            accentSoft = Color.parseColor("#3360C55B"),
            success = Color.parseColor("#FF1F8A47"),
            footerBg = Color.parseColor("#FF0D3A1F"),
            footerText = Color.parseColor("#FFF2FAF2"),
            footerAccent = Color.parseColor("#FFA5E6A1"),
            badgeBg = Color.parseColor("#FFD2F0CD"),
            badgeFg = Color.parseColor("#FF144B27"),
            padlockColor = Color.WHITE,
            towerWindow = Color.argb(135, 255, 255, 255),
        )
        ShareCardTheme.DARK_SAGE -> CardColors(
            outerBgTop = Color.parseColor("#FF1E3C2B"),
            outerBgBottom = Color.parseColor("#FF0E1813"),
            cardTop = Color.parseColor("#FF17221B"),
            cardBottom = Color.parseColor("#FF101814"),
            statBox = Color.parseColor("#CC1F2C24"),
            pillBg = Color.parseColor("#CC223027"),
            stroke = Color.parseColor("#FF2D3E33"),
            waveA = Color.parseColor("#24A5D6AE"),
            waveB = Color.parseColor("#186DD394"),
            textPrimary = Color.parseColor("#FFF0F6F0"),
            textSecondary = Color.parseColor("#FFABBAAe"),
            textMuted = Color.parseColor("#FF85968A"),
            accent = Color.parseColor("#FFA5D6AE"),
            accentDeep = Color.parseColor("#FF73C48A"),
            accentSoft = Color.parseColor("#2EA5D6AE"),
            success = Color.parseColor("#FF6DD394"),
            footerBg = Color.parseColor("#FF0A2416"),
            footerText = Color.parseColor("#FFF0F6F0"),
            footerAccent = Color.parseColor("#FFA5D6AE"),
            badgeBg = Color.parseColor("#FF23382A"),
            badgeFg = Color.parseColor("#FFA5D6AE"),
            padlockColor = Color.parseColor("#FF0A2416"),
            towerWindow = Color.argb(110, 10, 36, 22),
        )
        ShareCardTheme.CHARCOAL -> CardColors(
            outerBgTop = Color.parseColor("#FF141B17"),
            outerBgBottom = Color.parseColor("#FF050706"),
            cardTop = Color.parseColor("#FF121614"),
            cardBottom = Color.parseColor("#FF0A0D0B"),
            statBox = Color.parseColor("#CC1A201D"),
            pillBg = Color.parseColor("#CC1B221E"),
            stroke = Color.parseColor("#FF29322D"),
            waveA = Color.parseColor("#1AA5D6AE"),
            waveB = Color.parseColor("#106DD394"),
            textPrimary = Color.parseColor("#FFF5F8F5"),
            textSecondary = Color.parseColor("#FFA4B1A7"),
            textMuted = Color.parseColor("#FF7F8E84"),
            accent = Color.parseColor("#FFA5D6AE"),
            accentDeep = Color.parseColor("#FF82CA97"),
            accentSoft = Color.parseColor("#24A5D6AE"),
            success = Color.parseColor("#FF6DD394"),
            footerBg = Color.parseColor("#FF0B1C12"),
            footerText = Color.parseColor("#FFF5F8F5"),
            footerAccent = Color.parseColor("#FFA5D6AE"),
            badgeBg = Color.parseColor("#FF1D2922"),
            badgeFg = Color.parseColor("#FFA5D6AE"),
            padlockColor = Color.parseColor("#FF0B1C12"),
            towerWindow = Color.argb(115, 11, 28, 18),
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
