package com.appleclock.android.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.appleclock.android.ClockApplication
import com.appleclock.android.data.model.TimerItem
import com.appleclock.android.data.model.TimerState
import com.appleclock.android.service.AlarmRingingService
import com.appleclock.android.service.TimerForegroundService

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as ClockApplication
        val repository = app.repository
        val scheduler = app.alarmScheduler

        when (intent.action) {
            ACTION_ALARM_TRIGGER -> {
                val alarmId = intent.getLongExtra(EXTRA_ID, -1L)
                val isSleepAlarm = intent.getBooleanExtra(EXTRA_IS_SLEEP_ALARM, false)
                val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)

                if (!isSnooze) {
                    if (isSleepAlarm) {
                        val sleep = repository.sleepSchedule.value
                        if (!sleep.enabled) return
                        if (sleep.activeDays.isNotEmpty()) {
                            scheduler.scheduleSleepWakeUp(sleep)
                        } else {
                            repository.updateSleepSchedule(sleep.copy(enabled = false))
                        }
                    } else {
                        val alarm = repository.getAlarmById(alarmId)
                        if (alarm == null || !alarm.enabled) return
                        if (alarm.repeatDays.isNotEmpty()) {
                            scheduler.scheduleAlarm(alarm)
                        } else {
                            repository.setAlarmEnabled(alarmId, false)
                        }
                    }
                } else if (!isSleepAlarm && repository.getAlarmById(alarmId) == null) {
                    return
                }

                startRingingService(context, intent)
            }

            ACTION_TIMER_TRIGGER -> {
                val timerId = intent.getLongExtra(EXTRA_ID, -1L)
                val existingTimer = repository.getTimerById(timerId)
                if (existingTimer != null && existingTimer.state != TimerState.RUNNING) return
                repository.removeTimer(timerId)
                val stillActive = repository.timers.value.any {
                    it.state == TimerState.RUNNING || it.state == TimerState.PAUSED
                }
                TimerForegroundService.sync(context, stillActive)
                startRingingService(context, intent)
            }

            ACTION_DISMISS -> {
                AlarmRingingService.stop(context)
            }

            ACTION_SNOOZE -> {
                val alarmId = intent.getLongExtra(EXTRA_ID, -1L)
                val label = intent.getStringExtra(EXTRA_LABEL) ?: "Alarm"
                val soundUri = intent.getStringExtra(EXTRA_SOUND_URI)
                val isSleepAlarm = intent.getBooleanExtra(EXTRA_IS_SLEEP_ALARM, false)
                scheduler.scheduleSnooze(alarmId, label, soundUri, isSleepAlarm)
                AlarmRingingService.stop(context)
            }

            ACTION_REPEAT_TIMER -> {
                val label = intent.getStringExtra(EXTRA_LABEL) ?: "Timer"
                val soundUri = intent.getStringExtra(EXTRA_SOUND_URI)
                val durationMs = intent.getLongExtra(EXTRA_TIMER_DURATION_MS, 0L)
                if (durationMs > 0L) {
                    val now = System.currentTimeMillis()
                    val newTimer = TimerItem(
                        id = now,
                        label = label,
                        totalDurationMs = durationMs,
                        remainingMs = durationMs,
                        endTimeEpochMs = now + durationMs,
                        state = TimerState.RUNNING,
                        soundUri = soundUri
                    )
                    repository.addTimer(newTimer)
                    scheduler.scheduleTimer(newTimer)
                    TimerForegroundService.sync(context, true)
                }
                AlarmRingingService.stop(context)
            }
        }
    }

    private fun startRingingService(context: Context, source: Intent) {
        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            putExtras(source)
        }
        runCatching { context.startForegroundService(serviceIntent) }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.appleclock.android.ACTION_ALARM_TRIGGER"
        const val ACTION_TIMER_TRIGGER = "com.appleclock.android.ACTION_TIMER_TRIGGER"
        const val ACTION_DISMISS = "com.appleclock.android.ACTION_DISMISS"
        const val ACTION_SNOOZE = "com.appleclock.android.ACTION_SNOOZE"
        const val ACTION_REPEAT_TIMER = "com.appleclock.android.ACTION_REPEAT_TIMER"

        const val EXTRA_ID = "extra_id"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_SOUND_URI = "extra_sound_uri"
        const val EXTRA_SNOOZE_ENABLED = "extra_snooze_enabled"
        const val EXTRA_IS_TIMER = "extra_is_timer"
        const val EXTRA_IS_SLEEP_ALARM = "extra_is_sleep_alarm"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_STOP_PLAYING = "extra_stop_playing"
        const val EXTRA_TIMER_DURATION_MS = "extra_timer_duration_ms"
    }
}
