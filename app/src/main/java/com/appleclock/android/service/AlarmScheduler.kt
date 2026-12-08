package com.appleclock.android.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.appleclock.android.MainActivity
import com.appleclock.android.data.ClockRepository
import com.appleclock.android.data.model.AlarmItem
import com.appleclock.android.data.model.SleepSchedule
import com.appleclock.android.data.model.TimerItem
import com.appleclock.android.data.model.TimerState
import com.appleclock.android.receiver.AlarmReceiver

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(alarm: AlarmItem) {
        if (!alarm.enabled) {
            cancelAlarm(alarm.id)
            return
        }
        val triggerAt = AlarmCalculator.nextTriggerEpochMillis(alarm)
        scheduleExactTrigger(
            requestCode = alarmRequestCode(alarm.id),
            triggerAtEpochMs = triggerAt,
            intent = buildAlarmIntent(
                id = alarm.id,
                label = alarm.label.ifBlank { "Alarm" },
                soundUri = alarm.soundUri,
                snoozeEnabled = alarm.snoozeEnabled,
                isTimer = false,
                isSleepAlarm = false
            )
        )
    }

    fun scheduleSnooze(
        alarmId: Long,
        label: String,
        soundUri: String?,
        isSleepAlarm: Boolean
    ) {
        val triggerAt = AlarmCalculator.snoozeTriggerEpochMillis()
        scheduleExactTrigger(
            requestCode = snoozeRequestCode(alarmId),
            triggerAtEpochMs = triggerAt,
            intent = buildAlarmIntent(
                id = alarmId,
                label = "$label (Snoozed)",
                soundUri = soundUri,
                snoozeEnabled = true,
                isTimer = false,
                isSleepAlarm = isSleepAlarm,
                isSnooze = true
            )
        )
    }

    fun cancelAlarm(alarmId: Long) {
        cancelRequest(alarmRequestCode(alarmId), AlarmReceiver.ACTION_ALARM_TRIGGER)
        cancelRequest(snoozeRequestCode(alarmId), AlarmReceiver.ACTION_ALARM_TRIGGER)
    }

    fun scheduleSleepWakeUp(schedule: SleepSchedule) {
        if (!schedule.enabled) {
            cancelAlarm(SleepSchedule.SLEEP_ALARM_ID)
            return
        }
        val triggerAt = AlarmCalculator.nextSleepWakeTriggerEpochMillis(schedule)
        scheduleExactTrigger(
            requestCode = alarmRequestCode(SleepSchedule.SLEEP_ALARM_ID),
            triggerAtEpochMs = triggerAt,
            intent = buildAlarmIntent(
                id = SleepSchedule.SLEEP_ALARM_ID,
                label = "Wake Up",
                soundUri = schedule.soundUri,
                snoozeEnabled = schedule.snoozeEnabled,
                isTimer = false,
                isSleepAlarm = true
            )
        )
    }

    fun scheduleTimer(timer: TimerItem) {
        val endTime = timer.endTimeEpochMs
        if (timer.state != TimerState.RUNNING || endTime == null) {
            cancelTimer(timer.id)
            return
        }
        scheduleExactTrigger(
            requestCode = timerRequestCode(timer.id),
            triggerAtEpochMs = endTime,
            intent = buildAlarmIntent(
                id = timer.id,
                label = timer.label.ifBlank { "Timer" },
                soundUri = timer.soundUri,
                snoozeEnabled = false,
                isTimer = true,
                isSleepAlarm = false,
                stopPlayingOnEnd = timer.stopPlayingOnEnd,
                timerDurationMs = timer.totalDurationMs
            )
        )
    }

    fun cancelTimer(timerId: Long) {
        cancelRequest(timerRequestCode(timerId), AlarmReceiver.ACTION_TIMER_TRIGGER)
    }

    fun rescheduleAll(repository: ClockRepository) {
        repository.alarms.value.filter { it.enabled }.forEach { scheduleAlarm(it) }
        val sleep = repository.sleepSchedule.value
        if (sleep.enabled) {
            scheduleSleepWakeUp(sleep)
        }
        val now = System.currentTimeMillis()
        repository.timers.value
            .filter { it.state == TimerState.RUNNING && (it.endTimeEpochMs ?: 0L) > now }
            .forEach { scheduleTimer(it) }
    }

    private fun scheduleExactTrigger(
        requestCode: Int,
        triggerAtEpochMs: Long,
        intent: Intent
    ) {
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showAppIntent = PendingIntent.getActivity(
            context,
            requestCode + 1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (canScheduleExactAlarms()) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtEpochMs, showAppIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtEpochMs,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtEpochMs,
                pendingIntent
            )
        }
    }

    private fun cancelRequest(requestCode: Int, action: String) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildAlarmIntent(
        id: Long,
        label: String,
        soundUri: String?,
        snoozeEnabled: Boolean,
        isTimer: Boolean,
        isSleepAlarm: Boolean,
        isSnooze: Boolean = false,
        stopPlayingOnEnd: Boolean = false,
        timerDurationMs: Long = 0L
    ): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            action = if (isTimer) AlarmReceiver.ACTION_TIMER_TRIGGER else AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(AlarmReceiver.EXTRA_ID, id)
            putExtra(AlarmReceiver.EXTRA_LABEL, label)
            putExtra(AlarmReceiver.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_ENABLED, snoozeEnabled)
            putExtra(AlarmReceiver.EXTRA_IS_TIMER, isTimer)
            putExtra(AlarmReceiver.EXTRA_IS_SLEEP_ALARM, isSleepAlarm)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
            putExtra(AlarmReceiver.EXTRA_STOP_PLAYING, stopPlayingOnEnd)
            putExtra(AlarmReceiver.EXTRA_TIMER_DURATION_MS, timerDurationMs)
        }
    }

    private fun alarmRequestCode(alarmId: Long): Int = (alarmId.hashCode() and 0x0FFFFFFF)
    private fun snoozeRequestCode(alarmId: Long): Int = ((alarmId.hashCode() and 0x0FFFFFFF) xor 0x10000000)
    private fun timerRequestCode(timerId: Long): Int = ((timerId.hashCode() and 0x0FFFFFFF) xor 0x20000000)
}
