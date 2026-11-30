package com.appleclock.android.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.appleclock.android.ClockApplication
import com.appleclock.android.MainActivity
import com.appleclock.android.data.model.TimerItem
import com.appleclock.android.data.model.TimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as ClockApplication

        when (intent?.action) {
            ACTION_PAUSE_RESUME -> {
                val timerId = intent.getLongExtra(EXTRA_TIMER_ID, -1L)
                handlePauseResume(app, timerId)
            }
            ACTION_CANCEL -> {
                val timerId = intent.getLongExtra(EXTRA_TIMER_ID, -1L)
                if (timerId != -1L) {
                    app.alarmScheduler.cancelTimer(timerId)
                    app.repository.removeTimer(timerId)
                }
            }
        }

        val active = activeTimers(app)
        if (active.isEmpty()) {
            tickJob?.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification(active))
        if (active.any { it.state == TimerState.RUNNING }) {
            startTicking(app)
        } else {
            tickJob?.cancel()
            tickJob = null
        }
        return START_STICKY
    }

    private fun handlePauseResume(app: ClockApplication, timerId: Long) {
        val existing = app.repository.getTimerById(timerId) ?: return
        val now = System.currentTimeMillis()
        if (existing.state == TimerState.RUNNING) {
            val remaining = existing.currentRemainingMs(now)
            val paused = existing.copy(
                remainingMs = remaining,
                endTimeEpochMs = null,
                state = TimerState.PAUSED
            )
            app.alarmScheduler.cancelTimer(timerId)
            app.repository.updateTimer(paused)
        } else if (existing.state == TimerState.PAUSED && existing.remainingMs > 0L) {
            val resumed = existing.copy(
                endTimeEpochMs = now + existing.remainingMs,
                state = TimerState.RUNNING
            )
            app.repository.updateTimer(resumed)
            app.alarmScheduler.scheduleTimer(resumed)
        }
    }

    private fun activeTimers(app: ClockApplication): List<TimerItem> {
        val now = System.currentTimeMillis()
        return app.repository.timers.value.filter {
            (it.state == TimerState.RUNNING && it.currentRemainingMs(now) > 0L) ||
                (it.state == TimerState.PAUSED && it.remainingMs > 0L)
        }
    }

    private fun startTicking(app: ClockApplication) {
        if (tickJob?.isActive == true) return
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        tickJob = scope.launch {
            while (isActive) {
                val active = activeTimers(app)
                if (active.isEmpty()) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                notificationManager.notify(NOTIFICATION_ID, buildNotification(active))
                if (active.none { it.state == TimerState.RUNNING }) break
                delay(1000L)
            }
        }
    }

    private fun buildNotification(active: List<TimerItem>): Notification {
        val now = System.currentTimeMillis()
        val running = active.filter { it.state == TimerState.RUNNING }
        val primary = running.minByOrNull { it.currentRemainingMs(now) }
            ?: active.first()

        val remainingMs = primary.currentRemainingMs(now)
        val remainingText = formatCountdown(remainingMs)
        val isRunning = primary.state == TimerState.RUNNING

        val baseLabel = primary.label.ifBlank { "Timer" }
        val title = if (active.size == 1) {
            baseLabel
        } else {
            "$baseLabel (+${active.size - 1})"
        }
        val subtitle = if (isRunning) {
            "$remainingText remaining"
        } else {
            "Paused · $remainingText"
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            200,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, 3)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumeIntent = PendingIntent.getService(
            this,
            201,
            Intent(this, TimerForegroundService::class.java).apply {
                action = ACTION_PAUSE_RESUME
                putExtra(EXTRA_TIMER_ID, primary.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this,
            202,
            Intent(this, TimerForegroundService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_TIMER_ID, primary.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val progressPercent = if (primary.totalDurationMs > 0L) {
            ((remainingMs * 100L) / primary.totalDurationMs).toInt().coerceIn(0, 100)
        } else {
            0
        }

        return HyperIslandHelper.buildTimerNotification(
            context = this,
            title = title,
            subtitle = subtitle,
            shortChipText = if (isRunning) remainingText else "Paused",
            isRunning = isRunning,
            endTimeEpochMs = if (isRunning) primary.endTimeEpochMs else null,
            progressPercent = progressPercent,
            contentIntent = openAppIntent,
            pauseResumeIntent = pauseResumeIntent,
            cancelIntent = cancelIntent
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 9002
        const val ACTION_PAUSE_RESUME = "com.appleclock.android.ACTION_TIMER_PAUSE_RESUME"
        const val ACTION_CANCEL = "com.appleclock.android.ACTION_TIMER_CANCEL"
        const val EXTRA_TIMER_ID = "extra_timer_id"

        fun sync(context: Context, hasActiveTimers: Boolean) {
            val intent = Intent(context, TimerForegroundService::class.java)
            if (hasActiveTimers) {
                runCatching { context.startForegroundService(intent) }
            } else {
                context.stopService(intent)
            }
        }

        fun formatCountdown(ms: Long): String {
            val totalSeconds = ((ms + 999L) / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0) {
                String.format("%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format("%02d:%02d", minutes, seconds)
            }
        }
    }
}
