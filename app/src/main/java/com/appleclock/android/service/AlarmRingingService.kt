package com.appleclock.android.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.appleclock.android.ClockApplication
import com.appleclock.android.R
import com.appleclock.android.receiver.AlarmReceiver
import com.appleclock.android.ui.ringing.AlarmRingingActivity

class AlarmRingingService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val id = intent?.getLongExtra(AlarmReceiver.EXTRA_ID, -1L) ?: -1L
        val label = intent?.getStringExtra(AlarmReceiver.EXTRA_LABEL) ?: "Alarm"
        val soundUri = intent?.getStringExtra(AlarmReceiver.EXTRA_SOUND_URI)
        val snoozeEnabled = intent?.getBooleanExtra(AlarmReceiver.EXTRA_SNOOZE_ENABLED, true) ?: true
        val isTimer = intent?.getBooleanExtra(AlarmReceiver.EXTRA_IS_TIMER, false) ?: false
        val isSleepAlarm = intent?.getBooleanExtra(AlarmReceiver.EXTRA_IS_SLEEP_ALARM, false) ?: false
        val stopPlaying = intent?.getBooleanExtra(AlarmReceiver.EXTRA_STOP_PLAYING, false) ?: false
        val timerDurationMs = intent?.getLongExtra(AlarmReceiver.EXTRA_TIMER_DURATION_MS, 0L) ?: 0L

        if (isTimer && stopPlaying) {
            pauseActiveMediaPlayback()
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildRingingNotification(
            id = id,
            label = label,
            soundUri = soundUri,
            snoozeEnabled = snoozeEnabled,
            isTimer = isTimer,
            isSleepAlarm = isSleepAlarm,
            timerDurationMs = timerDurationMs
        )

        startForeground(NOTIFICATION_ID, notification)
        startSound(soundUri)
        startVibration()

        // Launch full-screen ringing UI
        val activityIntent = buildRingingActivityIntent(
            id = id,
            label = label,
            soundUri = soundUri,
            snoozeEnabled = snoozeEnabled,
            isTimer = isTimer,
            isSleepAlarm = isSleepAlarm,
            timerDurationMs = timerDurationMs
        )
        runCatching { startActivity(activityIntent) }

        return START_NOT_STICKY
    }

    private fun pauseActiveMediaPlayback() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .build()
        audioManager.requestAudioFocus(focusRequest)
        audioManager.abandonAudioFocusRequest(focusRequest)
    }

    private fun startSound(soundUriString: String?) {
        stopSound()
        val uri = soundUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: return

        runCatching {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmRingingService, uri)
                isLooping = true
                prepare()
                start()
            }
        }
    }

    private fun startVibration() {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = vib
        val pattern = longArrayOf(0, 600, 400, 600, 800)
        runCatching {
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun stopSound() {
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    private fun stopVibration() {
        vibrator?.runCatching { cancel() }
        vibrator = null
    }

    private fun stopAlarmAndSelf() {
        stopSound()
        stopVibration()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSound()
        stopVibration()
        super.onDestroy()
    }

    private fun buildRingingActivityIntent(
        id: Long,
        label: String,
        soundUri: String?,
        snoozeEnabled: Boolean,
        isTimer: Boolean,
        isSleepAlarm: Boolean,
        timerDurationMs: Long
    ): Intent {
        return Intent(this, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmReceiver.EXTRA_ID, id)
            putExtra(AlarmReceiver.EXTRA_LABEL, label)
            putExtra(AlarmReceiver.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_ENABLED, snoozeEnabled)
            putExtra(AlarmReceiver.EXTRA_IS_TIMER, isTimer)
            putExtra(AlarmReceiver.EXTRA_IS_SLEEP_ALARM, isSleepAlarm)
            putExtra(AlarmReceiver.EXTRA_TIMER_DURATION_MS, timerDurationMs)
        }
    }

    private fun buildRingingNotification(
        id: Long,
        label: String,
        soundUri: String?,
        snoozeEnabled: Boolean,
        isTimer: Boolean,
        isSleepAlarm: Boolean,
        timerDurationMs: Long
    ): Notification {
        val fullScreenIntent = PendingIntent.getActivity(
            this,
            100,
            buildRingingActivityIntent(id, label, soundUri, snoozeEnabled, isTimer, isSleepAlarm, timerDurationMs),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = PendingIntent.getBroadcast(
            this,
            101,
            Intent(this, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_DISMISS
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, ClockApplication.CHANNEL_ALARM_RINGING)
            .setSmallIcon(if (isTimer) R.drawable.ic_stat_timer else R.drawable.ic_stat_alarm)
            .setColor(0xFFFF9F0A.toInt())
            .setContentTitle(if (isTimer) "Timer" else "Alarm")
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenIntent, true)
            .setContentIntent(fullScreenIntent)
            .addAction(0, "Stop", dismissIntent)

        if (!isTimer && snoozeEnabled) {
            val snoozeIntent = PendingIntent.getBroadcast(
                this,
                102,
                Intent(this, AlarmReceiver::class.java).apply {
                    action = AlarmReceiver.ACTION_SNOOZE
                    putExtra(AlarmReceiver.EXTRA_ID, id)
                    putExtra(AlarmReceiver.EXTRA_LABEL, label)
                    putExtra(AlarmReceiver.EXTRA_SOUND_URI, soundUri)
                    putExtra(AlarmReceiver.EXTRA_IS_SLEEP_ALARM, isSleepAlarm)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Snooze", snoozeIntent)
        } else if (isTimer && timerDurationMs > 0L) {
            val repeatIntent = PendingIntent.getBroadcast(
                this,
                103,
                Intent(this, AlarmReceiver::class.java).apply {
                    action = AlarmReceiver.ACTION_REPEAT_TIMER
                    putExtra(AlarmReceiver.EXTRA_LABEL, label)
                    putExtra(AlarmReceiver.EXTRA_SOUND_URI, soundUri)
                    putExtra(AlarmReceiver.EXTRA_TIMER_DURATION_MS, timerDurationMs)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Repeat", repeatIntent)
        }

        return builder.build()
    }

    companion object {
        const val NOTIFICATION_ID = 9001
        const val ACTION_STOP = "com.appleclock.android.ACTION_STOP_RINGING"

        fun stop(context: Context) {
            context.stopService(Intent(context, AlarmRingingService::class.java))
        }
    }
}
