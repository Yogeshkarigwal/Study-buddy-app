package com.strawbie.study.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Handles Strawbie's 4:00 AM local day rollover so late-night studying
 * past midnight still counts toward the current study day.
 */
object DayKeyHelper {
    const val RESET_HOUR = 4
    private val keyFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun currentStudyDate(now: LocalDateTime = LocalDateTime.now()): LocalDate {
        return now.minusHours(RESET_HOUR.toLong()).toLocalDate()
    }

    fun currentDayKey(now: LocalDateTime = LocalDateTime.now()): String {
        return currentStudyDate(now).format(keyFormatter)
    }

    fun studyDateFromMillis(epochMillis: Long): LocalDate {
        val dt = Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
        return currentStudyDate(dt)
    }

    fun dayKeyFromDate(date: LocalDate): String = date.format(keyFormatter)

    fun parseDayKey(dayKey: String): LocalDate = LocalDate.parse(dayKey, keyFormatter)

    /** Returns the last 7 study days ending with today (oldest -> newest). */
    fun lastSevenDays(today: LocalDate = currentStudyDate()): List<LocalDate> {
        return (6 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
    }

    fun shortWeekday(date: LocalDate): String {
        return date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2)
    }

    fun formatDuration(seconds: Long): String {
        val clamped = seconds.coerceAtLeast(0L)
        val hours = clamped / 3600
        val mins = (clamped % 3600) / 60
        val secs = clamped % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatReminderTime(minutesOfDay: Int): String {
        val hour24 = (minutesOfDay / 60).coerceIn(0, 23)
        val minute = (minutesOfDay % 60).coerceIn(0, 59)
        val suffix = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    }
}
