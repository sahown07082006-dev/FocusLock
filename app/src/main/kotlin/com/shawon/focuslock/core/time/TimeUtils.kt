package com.shawon.focuslock.core.time

import com.shawon.focuslock.core.i18n.TimeStrings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TimeUtils {

    fun dayKeyFromMillis(
        wallTimeMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = wallTimeMillis }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun todayDayKey(timeZone: TimeZone = TimeZone.getDefault()): String {
        return dayKeyFromMillis(System.currentTimeMillis(), timeZone)
    }

    fun dayKeyOffset(
        baseDayKey: String,
        daysDelta: Int,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val cal = calendarFromDayKey(baseDayKey, timeZone) ?: Calendar.getInstance(timeZone)
        cal.add(Calendar.DAY_OF_YEAR, daysDelta)
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun calendarFromDayKey(
        dayKey: String,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Calendar? {
        val parts = dayKey.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
    }

    fun currentDayOfWeekIso(
        wallTimeMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = wallTimeMillis }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun formatCountdown(remainingMillis: Long): String {
        val safeSeconds = ((remainingMillis.coerceAtLeast(0L) + 999L) / 1000L)
        val days = safeSeconds / 86_400L
        val hours = (safeSeconds % 86_400L) / 3600L
        val minutes = (safeSeconds % 3600L) / 60L
        val seconds = safeSeconds % 60L
        return when {
            days > 0L -> String.format(Locale.US, "%dd %02d:%02d:%02d", days, hours, minutes, seconds)
            hours > 0L -> String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            else -> String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationMinutes(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val d = safe / 1440
        val h = (safe % 1440) / 60
        val m = safe % 60
        return when {
            d > 0 && h > 0 -> "${d}d ${h}h"
            d > 0 -> "${d}d"
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatDurationMillisShort(millis: Long): String {
        val totalMinutes = (millis.coerceAtLeast(0L) / 60_000L).toInt()
        return if (totalMinutes == 0 && millis > 0L) {
            "${(millis / 1000L).coerceAtLeast(1L)}s"
        } else {
            formatDurationMinutes(totalMinutes)
        }
    }

    fun formatTimeOfDay(hour24: Int, minute: Int): String {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val suffix = if (h < 12) "AM" else "PM"
        val displayHour = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", displayHour, m, suffix)
    }

    fun dayShortLabel(isoDay: Int): String = when (isoDay) {
        1 -> "M"; 2 -> "T"; 3 -> "W"; 4 -> "T"; 5 -> "F"; 6 -> "S"; 7 -> "S"; else -> "?"
    }

    fun dayFullShortLabel(isoDay: Int): String = when (isoDay) {
        1 -> "Mon"; 2 -> "Tue"; 3 -> "Wed"; 4 -> "Thu"; 5 -> "Fri"; 6 -> "Sat"; 7 -> "Sun"; else -> "?"
    }

    fun String.toAsciiDigits(): String {
        val sb = StringBuilder(length)
        for (ch in this) {
            if (ch in '0'..'9') {
                sb.append(ch)
            } else if (Character.isDigit(ch)) {
                val d = Character.digit(ch, 10)
                if (d in 0..9) sb.append(('0'.code + d).toChar()) else sb.append(ch)
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDateWithAsciiDigits(wallMillis: Long, pattern: String, isBangla: Boolean): String {
        val locale = if (isBangla) Locale("bn", "BD") else Locale.ENGLISH
        return SimpleDateFormat(pattern, locale).format(Date(wallMillis)).toAsciiDigits()
    }

    fun formatDurationMinutes(minutes: Int, t: TimeStrings): String {
        val safe = minutes.coerceAtLeast(0)
        val d = safe / 1440
        val h = (safe % 1440) / 60
        val m = safe % 60
        return when {
            d > 0 && h > 0 -> "$d${t.unitDay} $h${t.unitHour}"
            d > 0 -> "$d${t.unitDay}"
            h > 0 && m > 0 -> "$h${t.unitHour} $m${t.unitMin}"
            h > 0 -> "$h${t.unitHour}"
            else -> "$m${t.unitMin}"
        }
    }

    fun formatDurationMillisShort(millis: Long, t: TimeStrings): String {
        val totalMinutes = (millis.coerceAtLeast(0L) / 60_000L).toInt()
        return if (totalMinutes == 0 && millis > 0L) {
            "${(millis / 1000L).coerceAtLeast(1L)}${t.unitSec}"
        } else {
            formatDurationMinutes(totalMinutes, t)
        }
    }

    fun dayShortLabel(isoDay: Int, t: TimeStrings): String =
        t.daysShort.getOrElse(isoDay - 1) { "?" }

    fun dayFullShortLabel(isoDay: Int, t: TimeStrings): String =
        t.daysMed.getOrElse(isoDay - 1) { "?" }
}
