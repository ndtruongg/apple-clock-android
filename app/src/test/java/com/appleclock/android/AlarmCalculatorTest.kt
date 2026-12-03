package com.appleclock.android

import com.appleclock.android.service.AlarmCalculator
import com.appleclock.android.service.TimerForegroundService
import com.appleclock.android.ui.ClockViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmCalculatorTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun oneShotAlarmLaterTodaySchedulesSameDay() {
        // Thursday 2026-11-26 08:00 UTC
        val now = ZonedDateTime.of(2026, 11, 26, 8, 0, 0, 0, utc)
        val triggerMs = AlarmCalculator.nextTriggerEpochMillis(
            hour = 9,
            minute = 30,
            repeatDays = emptySet(),
            now = now
        )
        val expected = ZonedDateTime.of(2026, 11, 26, 9, 30, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(expected, triggerMs)
    }

    @Test
    fun oneShotAlarmInPastSchedulesTomorrow() {
        val now = ZonedDateTime.of(2026, 11, 26, 10, 0, 0, 0, utc)
        val triggerMs = AlarmCalculator.nextTriggerEpochMillis(
            hour = 7,
            minute = 15,
            repeatDays = emptySet(),
            now = now
        )
        val expected = ZonedDateTime.of(2026, 11, 27, 7, 15, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(expected, triggerMs)
    }

    @Test
    fun repeatingAlarmSkipsToNextMatchingDay() {
        // 2026-11-26 is Thursday (DayOfWeek value = 4)
        val now = ZonedDateTime.of(2026, 11, 26, 10, 0, 0, 0, utc)
        // Monday (1) at 07:00 -> next Monday is 2026-11-30
        val triggerMs = AlarmCalculator.nextTriggerEpochMillis(
            hour = 7,
            minute = 0,
            repeatDays = setOf(1),
            now = now
        )
        val expected = ZonedDateTime.of(2026, 11, 30, 7, 0, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(expected, triggerMs)
    }

    @Test
    fun snoozeAddsNineMinutes() {
        val base = 1_700_000_000_000L
        assertEquals(base + 9 * 60_000L, AlarmCalculator.snoozeTriggerEpochMillis(base))
    }

    @Test
    fun repeatSummaryMatchesApplePhrasing() {
        assertEquals("", AlarmCalculator.formatRepeatSummary(emptySet()))
        assertEquals("Every day", AlarmCalculator.formatRepeatSummary(setOf(1, 2, 3, 4, 5, 6, 7)))
        assertEquals("Weekdays", AlarmCalculator.formatRepeatSummary(setOf(1, 2, 3, 4, 5)))
        assertEquals("Weekends", AlarmCalculator.formatRepeatSummary(setOf(6, 7)))
        assertEquals("Sun, Tue, Thu", AlarmCalculator.formatRepeatSummary(setOf(7, 2, 4)))
    }

    @Test
    fun formatTime12HourHandlesMidnightNoonAndPm() {
        assertEquals("12:05" to "AM", AlarmCalculator.formatTime12Hour(0, 5))
        assertEquals("12:30" to "PM", AlarmCalculator.formatTime12Hour(12, 30))
        assertEquals("11:59" to "PM", AlarmCalculator.formatTime12Hour(23, 59))
        assertEquals("7:00" to "AM", AlarmCalculator.formatTime12Hour(7, 0))
    }

    @Test
    fun stopwatchAndTimerFormattingIsAccurate() {
        assertEquals("00:00.00", ClockViewModel.formatStopwatchTime(0L))
        assertEquals("01:05.42", ClockViewModel.formatStopwatchTime(65_429L))
        assertEquals("1:01:05.09", ClockViewModel.formatStopwatchTime(3_665_091L))

        assertEquals("05:00", TimerForegroundService.formatCountdown(300_000L))
        assertEquals("1:00:01", TimerForegroundService.formatCountdown(3_600_100L))
    }

    @Test
    fun formatTimeUntilAlarmHandlesMinutesHoursAndDays() {
        val now = 1_700_000_000_000L
        assertEquals(
            "Alarm set for less than 1 minute from now",
            AlarmCalculator.formatTimeUntilAlarm(now + 45_000L, now)
        )
        assertEquals(
            "Alarm set for 1 minute from now",
            AlarmCalculator.formatTimeUntilAlarm(now + 60_000L, now)
        )
        assertEquals(
            "Alarm set for 25 minutes from now",
            AlarmCalculator.formatTimeUntilAlarm(now + 25 * 60_000L, now)
        )
        assertEquals(
            "Alarm set for 7 hours and 15 minutes from now",
            AlarmCalculator.formatTimeUntilAlarm(now + (7 * 60 + 15) * 60_000L, now)
        )
        assertEquals(
            "Alarm set for 2 days, 5 hours and 10 minutes from now",
            AlarmCalculator.formatTimeUntilAlarm(now + ((2 * 24 + 5) * 60 + 10) * 60_000L, now)
        )
    }
}
