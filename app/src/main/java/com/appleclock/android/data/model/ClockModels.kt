package com.appleclock.android.data.model

import kotlinx.serialization.Serializable

@Serializable
data class WorldCity(
    val id: String,
    val cityName: String,
    val countryName: String,
    val zoneId: String
)

@Serializable
data class AlarmItem(
    val id: Long,
    val hour: Int, // 0..23
    val minute: Int, // 0..59
    val label: String = "Alarm",
    val enabled: Boolean = true,
    val repeatDays: Set<Int> = emptySet(), // 1=Mon .. 7=Sun (java.time.DayOfWeek.value)
    val soundUri: String? = null,
    val soundTitle: String = "Default Alarm",
    val snoozeEnabled: Boolean = true
)

@Serializable
data class SleepSchedule(
    val enabled: Boolean = false,
    val bedtimeHour: Int = 23,
    val bedtimeMinute: Int = 0,
    val wakeHour: Int = 7,
    val wakeMinute: Int = 0,
    val activeDays: Set<Int> = setOf(1, 2, 3, 4, 5), // Weekdays by default
    val soundUri: String? = null,
    val soundTitle: String = "Early Riser",
    val snoozeEnabled: Boolean = true
) {
    companion object {
        const val SLEEP_ALARM_ID = -1001L
    }
}

data class StopwatchLap(
    val lapNumber: Int,
    val lapDurationMs: Long,
    val totalDurationMs: Long
)

@Serializable
enum class TimerState {
    RUNNING,
    PAUSED,
    FINISHED
}

@Serializable
data class TimerItem(
    val id: Long,
    val label: String = "Timer",
    val totalDurationMs: Long,
    val remainingMs: Long,
    val endTimeEpochMs: Long? = null,
    val state: TimerState = TimerState.RUNNING,
    val soundUri: String? = null,
    val soundTitle: String = "Radar",
    val stopPlayingOnEnd: Boolean = false
) {
    fun currentRemainingMs(nowEpochMs: Long): Long {
        return when (state) {
            TimerState.RUNNING -> {
                val end = endTimeEpochMs ?: return remainingMs
                (end - nowEpochMs).coerceAtLeast(0L)
            }
            TimerState.PAUSED -> remainingMs.coerceAtLeast(0L)
            TimerState.FINISHED -> 0L
        }
    }
}

@Serializable
data class RecentTimer(
    val id: Long,
    val durationMs: Long,
    val label: String = "",
    val soundUri: String? = null,
    val soundTitle: String = "Radar",
    val stopPlayingOnEnd: Boolean = false
)

data class SoundOption(
    val title: String,
    val uri: String?,
    val isStopPlaying: Boolean = false
)
