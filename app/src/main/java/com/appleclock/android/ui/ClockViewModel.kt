package com.appleclock.android.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.appleclock.android.ClockApplication
import com.appleclock.android.data.model.AlarmItem
import com.appleclock.android.data.model.RecentTimer
import com.appleclock.android.data.model.SleepSchedule
import com.appleclock.android.data.model.TimerItem
import com.appleclock.android.data.model.TimerState
import com.appleclock.android.data.model.WorldCity
import com.appleclock.android.service.StopwatchUiState
import com.appleclock.android.service.TimerForegroundService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ClockViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ClockApplication
    private val repository = app.repository
    private val scheduler = app.alarmScheduler
    private val stopwatchManager = app.stopwatchManager

    val worldCities: StateFlow<List<WorldCity>> = repository.worldCities
    val alarms: StateFlow<List<AlarmItem>> = repository.alarms
    val sleepSchedule: StateFlow<SleepSchedule> = repository.sleepSchedule
    val timers: StateFlow<List<TimerItem>> = repository.timers
    val recentTimers: StateFlow<List<RecentTimer>> = repository.recentTimers
    val stopwatch: StateFlow<StopwatchUiState> = stopwatchManager.state

    // Shared real-time clock ticker (epoch millis) for World Clock & Timer countdown rendering
    private val _nowEpochMs = MutableStateFlow(System.currentTimeMillis())
    val nowEpochMs: StateFlow<Long> = _nowEpochMs.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                _nowEpochMs.value = System.currentTimeMillis()
                delay(200L)
            }
        }
        syncTimerService()
    }

    // region World Clock
    fun addWorldCity(city: WorldCity) = repository.addWorldCity(city)
    fun removeWorldCity(cityId: String) = repository.removeWorldCity(cityId)
    fun moveWorldCity(fromIndex: Int, toIndex: Int) = repository.moveWorldCity(fromIndex, toIndex)
    // endregion

    // region Alarms & Sleep Schedule
    fun saveAlarm(alarm: AlarmItem) {
        val saved = repository.upsertAlarm(alarm)
        if (saved.enabled) {
            scheduler.scheduleAlarm(saved)
        } else {
            scheduler.cancelAlarm(saved.id)
        }
    }

    fun deleteAlarm(alarmId: Long) {
        scheduler.cancelAlarm(alarmId)
        repository.deleteAlarm(alarmId)
    }

    fun toggleAlarm(alarmId: Long, enabled: Boolean) {
        val updated = repository.setAlarmEnabled(alarmId, enabled) ?: return
        if (enabled) {
            scheduler.scheduleAlarm(updated)
        } else {
            scheduler.cancelAlarm(alarmId)
        }
    }

    fun updateSleepSchedule(schedule: SleepSchedule) {
        repository.updateSleepSchedule(schedule)
        if (schedule.enabled) {
            scheduler.scheduleSleepWakeUp(schedule)
        } else {
            scheduler.cancelAlarm(SleepSchedule.SLEEP_ALARM_ID)
        }
    }
    // endregion

    // region Stopwatch (delegated to app-wide StopwatchManager for Hyper Island sync)
    fun toggleStopwatchStartStop() = stopwatchManager.toggleStartStop()
    fun lapOrResetStopwatch() = stopwatchManager.lapOrReset()
    // endregion

    // region Timers
    fun startNewTimer(
        durationMs: Long,
        label: String,
        soundUri: String?,
        soundTitle: String,
        stopPlayingOnEnd: Boolean
    ): Long? {
        if (durationMs <= 0L) return null
        val now = System.currentTimeMillis()
        val timer = TimerItem(
            id = now,
            label = label.ifBlank { "Timer" },
            totalDurationMs = durationMs,
            remainingMs = durationMs,
            endTimeEpochMs = now + durationMs,
            state = TimerState.RUNNING,
            soundUri = soundUri,
            soundTitle = soundTitle,
            stopPlayingOnEnd = stopPlayingOnEnd
        )
        repository.addTimer(timer)
        scheduler.scheduleTimer(timer)
        syncTimerService()
        return timer.id
    }

    fun pauseOrResumeTimer(timerId: Long) {
        val existing = repository.getTimerById(timerId) ?: return
        val now = System.currentTimeMillis()
        if (existing.state == TimerState.RUNNING) {
            val remaining = existing.currentRemainingMs(now)
            val paused = existing.copy(
                remainingMs = remaining,
                endTimeEpochMs = null,
                state = TimerState.PAUSED
            )
            scheduler.cancelTimer(timerId)
            repository.updateTimer(paused)
        } else if (existing.state == TimerState.PAUSED && existing.remainingMs > 0L) {
            val resumed = existing.copy(
                endTimeEpochMs = now + existing.remainingMs,
                state = TimerState.RUNNING
            )
            repository.updateTimer(resumed)
            scheduler.scheduleTimer(resumed)
        }
        syncTimerService()
    }

    fun cancelTimer(timerId: Long) {
        scheduler.cancelTimer(timerId)
        repository.removeTimer(timerId)
        syncTimerService()
    }

    fun removeRecentTimer(recentId: Long) {
        repository.removeRecentTimer(recentId)
    }

    private fun syncTimerService() {
        val hasActive = repository.timers.value.any {
            it.state == TimerState.RUNNING || it.state == TimerState.PAUSED
        }
        TimerForegroundService.sync(app, hasActive)
    }
    // endregion

    companion object {
        fun formatStopwatchTime(ms: Long): String {
            val safe = ms.coerceAtLeast(0L)
            val totalSeconds = safe / 1000L
            val centiseconds = (safe % 1000L) / 10L
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                String.format("%d:%02d:%02d.%02d", hours, minutes, seconds, centiseconds)
            } else {
                String.format("%02d:%02d.%02d", minutes, seconds, centiseconds)
            }
        }
    }
}
