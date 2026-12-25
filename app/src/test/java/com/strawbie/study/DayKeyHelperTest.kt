package com.strawbie.study

import com.strawbie.study.util.DayKeyHelper
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DayKeyHelperTest {

    @Test
    fun studyDayRollsOverAt4Am() {
        val lateNight = LocalDateTime.of(2026, 12, 25, 3, 59)
        assertEquals(LocalDate.of(2026, 12, 24), DayKeyHelper.currentStudyDate(lateNight))

        val afterReset = LocalDateTime.of(2026, 12, 25, 4, 0)
        assertEquals(LocalDate.of(2026, 12, 25), DayKeyHelper.currentStudyDate(afterReset))
    }

    @Test
    fun lastSevenDaysEndsWithToday() {
        val today = LocalDate.of(2026, 12, 25)
        val days = DayKeyHelper.lastSevenDays(today)
        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 12, 19), days.first())
        assertEquals(today, days.last())
    }

    @Test
    fun formatsDurationCleanly() {
        assertEquals("00:00", DayKeyHelper.formatDuration(0))
        assertEquals("25:00", DayKeyHelper.formatDuration(1500))
        assertEquals("1:05:09", DayKeyHelper.formatDuration(3909))
    }

    @Test
    fun formatsReminderTimeIn12HourClock() {
        assertEquals("12:05 AM", DayKeyHelper.formatReminderTime(5))
        assertEquals("9:30 AM", DayKeyHelper.formatReminderTime(9 * 60 + 30))
        assertEquals("12:00 PM", DayKeyHelper.formatReminderTime(12 * 60))
        assertEquals("8:45 PM", DayKeyHelper.formatReminderTime(20 * 60 + 45))
    }
}
