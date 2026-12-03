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

    /**
     * Formats human-readable English time remaining until an alarm rings, e.g.:
     * "Alarm set for 7 hours and 15 minutes from now"
     */
    fun formatTimeUntilAlarm(
        triggerEpochMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): String {
        val diffMs = (triggerEpochMillis - nowEpochMillis).coerceAtLeast(0L)
        val totalMinutes = diffMs / 60_000L
        if (totalMinutes < 1L) {
            return "Alarm set for less than 1 minute from now"
        }

        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val minutes = totalMinutes % 60L

        val parts = buildList {
            if (days > 0L) add(if (days == 1L) "1 day" else "$days days")
            if (hours > 0L) add(if (hours == 1L) "1 hour" else "$hours hours")
            if (minutes > 0L) add(if (minutes == 1L) "1 minute" else "$minutes minutes")
        }

        val joined = when (parts.size) {
            1 -> parts[0]
            2 -> "${parts[0]} and ${parts[1]}"
            else -> "${parts[0]}, ${parts[1]} and ${parts[2]}"
        }
        return "Alarm set for $joined from now"
    }
}
