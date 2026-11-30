package com.appleclock.android.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.appleclock.android.ClockApplication
import com.appleclock.android.data.model.TimerState
import com.appleclock.android.service.TimerForegroundService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val app = context.applicationContext as ClockApplication
                app.alarmScheduler.rescheduleAll(app.repository)
                val hasRunning = app.repository.timers.value.any { it.state == TimerState.RUNNING }
                TimerForegroundService.sync(context, hasRunning)
            }
        }
    }
}
