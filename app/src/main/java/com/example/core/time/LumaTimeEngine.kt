package com.example.core.time

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

/**
 * Single authoritative time, date, and timezone engine for LUMA.
 * Compatible with Android API 24+ without desugaring dependencies.
 * Stores calendar dates as ISO yyyy-MM-dd strings and timestamps as UTC epoch millis.
 */
object LumaTimeEngine {

    const val MINUTES_PER_DAY = 1440
    const val BLOCK_DURATION_MINUTES = 180
    const val BLOCKS_PER_DAY = 8

    fun resolveTimeZone(manualZoneId: String?): TimeZone {
        if (manualZoneId.isNullOrBlank() || manualZoneId == "SYSTEM") {
            return TimeZone.getDefault()
        }
        val tz = TimeZone.getTimeZone(manualZoneId)
        return if (tz.id == "GMT" && manualZoneId != "GMT" && manualZoneId != "UTC") {
            TimeZone.getDefault()
        } else {
            tz
        }
    }

    fun todayIso(
        nowMillis: Long = System.currentTimeMillis(),
        manualZoneId: String? = null
    ): String {
        val cal = Calendar.getInstance(resolveTimeZone(manualZoneId))
        cal.timeInMillis = nowMillis
        return formatIsoDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatIsoDate(year: Int, month1Based: Int, dayOfMonth: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, dayOfMonth)
    }

    fun parseIsoDate(dateIso: String): Triple<Int, Int, Int>? {
        val parts = dateIso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Triple(y, m, d)
    }

    fun calendarForIsoDate(
        dateIso: String,
        manualZoneId: String? = null,
        minuteOfDay: Int = 0
    ): Calendar {
        val tz = resolveTimeZone(manualZoneId)
        val cal = Calendar.getInstance(tz)
        val parsed = parseIsoDate(dateIso)
        if (parsed != null) {
            cal.set(Calendar.YEAR, parsed.first)
            cal.set(Calendar.MONTH, parsed.second - 1)
            cal.set(Calendar.DAY_OF_MONTH, parsed.third)
        }
        val clamped = minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1)
        cal.set(Calendar.HOUR_OF_DAY, clamped / 60)
        cal.set(Calendar.MINUTE, clamped % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun addDays(dateIso: String, deltaDays: Int, manualZoneId: String? = null): String {
        val cal = calendarForIsoDate(dateIso, manualZoneId, 12 * 60)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return formatIsoDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun daysBetween(startIso: String, endIso: String, manualZoneId: String? = null): Int {
        val startCal = calendarForIsoDate(startIso, manualZoneId, 12 * 60)
        val endCal = calendarForIsoDate(endIso, manualZoneId, 12 * 60)
        val diffMillis = endCal.timeInMillis - startCal.timeInMillis
        return kotlin.math.round(diffMillis / 86_400_000.0).toInt()
    }

    fun currentMinuteOfDay(
        nowMillis: Long = System.currentTimeMillis(),
        manualZoneId: String? = null
    ): Int {
        val cal = Calendar.getInstance(resolveTimeZone(manualZoneId))
        cal.timeInMillis = nowMillis
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    /** Returns 0..7 for the eight 3-hour blocks of the day. */
    fun blockIndexForMinute(minuteOfDay: Int): Int {
        return (minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1)) / BLOCK_DURATION_MINUTES
    }

    fun blockStartMinute(blockIndex: Int): Int = blockIndex.coerceIn(0, 7) * BLOCK_DURATION_MINUTES

    fun blockEndMinute(blockIndex: Int): Int = (blockIndex.coerceIn(0, 7) + 1) * BLOCK_DURATION_MINUTES

    /** 1 = Monday .. 7 = Sunday (ISO weekday convention). */
    fun isoDayOfWeek(dateIso: String, manualZoneId: String? = null): Int {
        val cal = calendarForIsoDate(dateIso, manualZoneId, 12 * 60)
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

    fun dayOfWeekLabel(isoDay: Int, locale: Locale = Locale.getDefault()): String {
        val cal = Calendar.getInstance(locale)
        val javaDay = when (isoDay) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            else -> Calendar.SUNDAY
        }
        cal.set(Calendar.DAY_OF_WEEK, javaDay)
        return SimpleDateFormat("EEE", locale).format(cal.time)
    }

    fun formatTime(
        minuteOfDay: Int,
        use24Hour: Boolean,
        locale: Locale = Locale.getDefault()
    ): String {
        val wrapped = ((minuteOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val h24 = wrapped / 60
        val m = wrapped % 60
        return if (use24Hour) {
            String.format(locale, "%02d:%02d", h24, m)
        } else {
            val amPm = if (h24 < 12) "AM" else "PM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            String.format(locale, "%d:%02d %s", h12, m, amPm)
        }
    }

    fun formatTimeFromMillis(
        epochMillis: Long,
        use24Hour: Boolean,
        manualZoneId: String? = null,
        locale: Locale = Locale.getDefault()
    ): String {
        val minute = currentMinuteOfDay(epochMillis, manualZoneId)
        return formatTime(minute, use24Hour, locale)
    }

    fun formatBlockRange(blockIndex: Int, use24Hour: Boolean, locale: Locale = Locale.getDefault()): String {
        val start = blockStartMinute(blockIndex)
        val end = blockEndMinute(blockIndex)
        val startLabel = formatHourShort(start / 60, use24Hour, locale)
        val endLabel = formatHourShort((end / 60) % 24, use24Hour, locale)
        return "$startLabel–$endLabel"
    }

    private fun formatHourShort(hour24: Int, use24Hour: Boolean, locale: Locale): String {
        return if (use24Hour) {
            String.format(locale, "%02d:00", hour24)
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            val h12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            "$h12 $amPm"
        }
    }

    fun formatDisplayDate(
        dateIso: String,
        manualZoneId: String? = null,
        locale: Locale = Locale.getDefault(),
        style: Int = DateFormat.MEDIUM
    ): String {
        val cal = calendarForIsoDate(dateIso, manualZoneId, 12 * 60)
        val df = DateFormat.getDateInstance(style, locale)
        df.timeZone = cal.timeZone
        return df.format(cal.time)
    }

    fun formatMonthYear(
        year: Int,
        month1Based: Int,
        locale: Locale = Locale.getDefault()
    ): String {
        val cal = Calendar.getInstance(locale)
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month1Based - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return SimpleDateFormat("MMMM yyyy", locale).format(cal.time)
    }

    fun formatDurationMinutes(totalMinutes: Int): String {
        val safe = max(0, totalMinutes)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    /** Computes duration in minutes between two epoch timestamps, safely handling overnight and DST transitions. */
    fun durationMinutesBetween(startMillis: Long, endMillis: Long): Int {
        if (endMillis <= startMillis) return 0
        return ((endMillis - startMillis) / 60_000L).toInt()
    }

    /** Builds overnight-safe epoch range from start minute and wake minute on a wake date. */
    fun buildSleepEpochRange(
        wakeDateIso: String,
        bedMinuteOfDay: Int,
        wakeMinuteOfDay: Int,
        manualZoneId: String? = null
    ): Pair<Long, Long> {
        val wakeCal = calendarForIsoDate(wakeDateIso, manualZoneId, wakeMinuteOfDay)
        val bedDateIso = if (bedMinuteOfDay > wakeMinuteOfDay) {
            addDays(wakeDateIso, -1, manualZoneId)
        } else {
            wakeDateIso
        }
        val bedCal = calendarForIsoDate(bedDateIso, manualZoneId, bedMinuteOfDay)
        return bedCal.timeInMillis to wakeCal.timeInMillis
    }

    /** Returns all ISO dates for a calendar month grid (42 cells = 6 weeks), respecting weekStart (1=Mon, 7=Sun). */
    fun monthGridDates(
        year: Int,
        month1Based: Int,
        weekStartIsoDay: Int = 1,
        manualZoneId: String? = null
    ): List<String> {
        val firstIso = formatIsoDate(year, month1Based, 1)
        val firstDayOfWeek = isoDayOfWeek(firstIso, manualZoneId) // 1..7
        val leadingDays = ((firstDayOfWeek - weekStartIsoDay) + 7) % 7
        val startIso = addDays(firstIso, -leadingDays, manualZoneId)
        return (0 until 42).map { offset -> addDays(startIso, offset, manualZoneId) }
    }

    fun yearMonthOf(dateIso: String): Pair<Int, Int> {
        val parsed = parseIsoDate(dateIso) ?: return 2026 to 1
        return parsed.first to parsed.second
    }

    fun monthDatesUpTo(
        year: Int,
        month1Based: Int,
        maxDateIso: String,
        manualZoneId: String? = null
    ): List<String> {
        val cal = calendarForIsoDate(formatIsoDate(year, month1Based, 1), manualZoneId, 12 * 60)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val list = mutableListOf<String>()
        for (day in 1..daysInMonth) {
            val iso = formatIsoDate(year, month1Based, day)
            if (iso <= maxDateIso) list.add(iso)
        }
        return list
    }

    fun availableCommonTimeZones(): List<String> = listOf(
        "SYSTEM",
        "UTC",
        "America/New_York",
        "America/Chicago",
        "America/Denver",
        "America/Los_Angeles",
        "America/Sao_Paulo",
        "Europe/London",
        "Europe/Paris",
        "Europe/Berlin",
        "Asia/Dubai",
        "Asia/Kolkata",
        "Asia/Singapore",
        "Asia/Tokyo",
        "Australia/Sydney"
    )
}
