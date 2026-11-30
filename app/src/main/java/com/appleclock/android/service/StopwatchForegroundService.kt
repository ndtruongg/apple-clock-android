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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StopwatchForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as ClockApplication
        val manager = app.stopwatchManager

        when (intent?.action) {
            ACTION_TOGGLE -> manager.toggleStartStop()
            ACTION_LAP_OR_RESET -> manager.lapOrReset()
        }

        val state = manager.state.value
        if (!state.isActiveOrPaused) {
            tickJob?.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification(manager, state))
        if (state.isRunning) {
            startTicking(manager)
        } else {
            tickJob?.cancel()
            tickJob = null
        }

        return START_STICKY
    }

    private fun startTicking(manager: StopwatchManager) {
        if (tickJob?.isActive == true) return
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        tickJob = scope.launch {
            while (isActive) {
                val state = manager.state.value
                if (!state.isActiveOrPaused) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                notificationManager.notify(NOTIFICATION_ID, buildNotification(manager, state))
                if (!state.isRunning) break
                delay(1000L)
            }
        }
    }

    private fun buildNotification(
        manager: StopwatchManager,
        state: StopwatchUiState
    ): Notification {
        val elapsedMs = manager.currentTotalElapsedMs()
        val elapsedCompact = formatCompactElapsed(elapsedMs)
        val lapInfo = if (state.laps.isNotEmpty()) "Lap ${state.laps.size + 1}" else "Stopwatch"
        val subtitle = if (state.isRunning) {
            "$lapInfo · $elapsedCompact"
        } else {
            "Paused · $elapsedCompact"
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            300,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, 2)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lapOrResetIntent = PendingIntent.getService(
            this,
            301,
            Intent(this, StopwatchForegroundService::class.java).apply {
                action = ACTION_LAP_OR_RESET
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = PendingIntent.getService(
            this,
            302,
            Intent(this, StopwatchForegroundService::class.java).apply {
                action = ACTION_TOGGLE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return HyperIslandHelper.buildStopwatchNotification(
            context = this,
            title = "Stopwatch",
            subtitle = subtitle,
            shortChipText = if (state.isRunning) elapsedCompact else "Paused",
            isRunning = state.isRunning,
            startEpochMs = manager.effectiveStartEpochMs(),
            contentIntent = openAppIntent,
            lapOrResetIntent = lapOrResetIntent,
            stopOrResumeIntent = toggleIntent
        )
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 9003
        const val ACTION_TOGGLE = "com.appleclock.android.ACTION_STOPWATCH_TOGGLE"
        const val ACTION_LAP_OR_RESET = "com.appleclock.android.ACTION_STOPWATCH_LAP_OR_RESET"

        fun sync(context: Context, active: Boolean) {
            val intent = Intent(context, StopwatchForegroundService::class.java)
            if (active) {
                runCatching { context.startForegroundService(intent) }
            } else {
                context.stopService(intent)
            }
        }

        fun formatCompactElapsed(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                String.format("%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format("%02d:%02d", minutes, seconds)
            }
        }
    }
}
