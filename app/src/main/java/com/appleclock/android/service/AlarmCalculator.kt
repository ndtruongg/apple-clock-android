package com.appleclock.android.service

import com.appleclock.android.data.model.AlarmItem
import com.appleclock.android.data.model.SleepSchedule
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

object AlarmCalculator {

    const val SNOOZE_MINUTES = 9L

    fun nextTriggerEpochMillis(
        hour: Int,
        minute: Int,
        repeatDays: Set<Int>,
        now: ZonedDateTime = ZonedDateTime.now(),
        zoneId: ZoneId = now.zone
    ): Long {
        val baseDate = now.toLocalDate()
        var candidate = ZonedDateTime.of(
            LocalDateTime.of(baseDate.year, baseDate.month, baseDate.dayOfMonth, hour, minute, 0, 0),
            zoneId
        )

        if (repeatDays.isEmpty()) {
            if (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(1)
            }
            return candidate.toInstant().toEpochMilli()
        }

        // Repeating alarm: search next 7 days including today if still in the future
        for (offsetDays in 0L..7L) {
            val dayCandidate = candidate.plusDays(offsetDays)
            if (dayCandidate.dayOfWeek.value in repeatDays && dayCandidate.isAfter(now)) {
                return dayCandidate.toInstant().toEpochMilli()
            }
        }

        return candidate.plusDays(1).toInstant().toEpochMilli()
    }

    fun nextTriggerEpochMillis(
        alarm: AlarmItem,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Long = nextTriggerEpochMillis(alarm.hour, alarm.minute, alarm.repeatDays, now)

    fun nextSleepWakeTriggerEpochMillis(
        schedule: SleepSchedule,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Long = nextTriggerEpochMillis(schedule.wakeHour, schedule.wakeMinute, schedule.activeDays, now)

    fun snoozeTriggerEpochMillis(nowEpochMillis: Long = System.currentTimeMillis()): Long {
        return nowEpochMillis + SNOOZE_MINUTES * 60_000L
    }

    /**
     * Formats repeat days in exact Apple Clock phrasing.
     */
    fun formatRepeatSummary(repeatDays: Set<Int>): String {
        if (repeatDays.isEmpty()) return ""
        val weekdays = setOf(1, 2, 3, 4, 5)
        val weekends = setOf(6, 7)
        val allDays = setOf(1, 2, 3, 4, 5, 6, 7)

        return when (repeatDays) {
            allDays -> "Every day"
            weekdays -> "Weekdays"
            weekends -> "Weekends"
            else -> {
                // Apple orders Sunday first in display
                val appleOrder = listOf(7, 1, 2, 3, 4, 5, 6)
                appleOrder.filter { it in repeatDays }.joinToString(", ") { shortDayName(it) }
            }
        }
    }

    fun shortDayName(dayOfWeekValue: Int): String = when (dayOfWeekValue) {
        DayOfWeek.SUNDAY.value -> "Sun"
        DayOfWeek.MONDAY.value -> "Mon"
        DayOfWeek.TUESDAY.value -> "Tue"
        DayOfWeek.WEDNESDAY.value -> "Wed"
        DayOfWeek.THURSDAY.value -> "Thu"
        DayOfWeek.FRIDAY.value -> "Fri"
        DayOfWeek.SATURDAY.value -> "Sat"
        else -> ""
    }

    fun fullRepeatDayName(dayOfWeekValue: Int): String = when (dayOfWeekValue) {
        DayOfWeek.SUNDAY.value -> "Every Sunday"
        DayOfWeek.MONDAY.value -> "Every Monday"
        DayOfWeek.TUESDAY.value -> "Every Tuesday"
        DayOfWeek.WEDNESDAY.value -> "Every Wednesday"
        DayOfWeek.THURSDAY.value -> "Every Thursday"
        DayOfWeek.FRIDAY.value -> "Every Friday"
        DayOfWeek.SATURDAY.value -> "Every Saturday"
        else -> ""
    }

    fun formatTime12Hour(hour24: Int, minute: Int): Pair<String, String> {
        val isPm = hour24 >= 12
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val timePart = String.format("%d:%02d", hour12, minute)
        val period = if (isPm) "PM" else "AM"
        return timePart to period
    }
}
