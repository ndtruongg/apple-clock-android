package com.appleclock.android

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.appleclock.android.data.ClockRepository
import com.appleclock.android.service.AlarmScheduler
import com.appleclock.android.service.StopwatchManager

class ClockApplication : Application() {

    lateinit var repository: ClockRepository
        private set

    lateinit var alarmScheduler: AlarmScheduler
        private set

    lateinit var stopwatchManager: StopwatchManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ClockRepository(this)
        alarmScheduler = AlarmScheduler(this)
        stopwatchManager = StopwatchManager(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM_RINGING,
            "Alarms & Finished Timers",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen alerts when an alarm or timer finishes"
            setBypassDnd(true)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        // IMPORTANCE_DEFAULT (silent) is required by Android 16 Live Updates & HyperOS 3 Hyper Island
        val liveClockChannel = NotificationChannel(
            CHANNEL_LIVE_CLOCK,
            "Hyper Island & Live Timers",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Live countdown timers and stopwatch in Hyper Island and status bar"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(liveClockChannel)
    }

    companion object {
        const val CHANNEL_ALARM_RINGING = "alarm_ringing_channel"
        const val CHANNEL_LIVE_CLOCK = "live_clock_channel"
    }
}
