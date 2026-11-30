package com.appleclock.android.ui.ringing

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appleclock.android.receiver.AlarmReceiver
import com.appleclock.android.service.AlarmRingingService
import com.appleclock.android.ui.theme.AppleClockTheme
import com.appleclock.android.ui.theme.IosColors
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class AlarmRingingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureLockScreenWake()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        val alarmId = intent.getLongExtra(AlarmReceiver.EXTRA_ID, -1L)
        val label = intent.getStringExtra(AlarmReceiver.EXTRA_LABEL) ?: "Alarm"
        val soundUri = intent.getStringExtra(AlarmReceiver.EXTRA_SOUND_URI)
        val snoozeEnabled = intent.getBooleanExtra(AlarmReceiver.EXTRA_SNOOZE_ENABLED, true)
        val isTimer = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_TIMER, false)
        val isSleepAlarm = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_SLEEP_ALARM, false)
        val timerDurationMs = intent.getLongExtra(AlarmReceiver.EXTRA_TIMER_DURATION_MS, 0L)

        setContent {
            AppleClockTheme {
                RingingScreen(
                    label = label,
                    isTimer = isTimer,
                    showPrimaryAction = if (isTimer) timerDurationMs > 0L else snoozeEnabled,
                    primaryActionLabel = if (isTimer) "Repeat" else "Snooze",
                    onPrimaryAction = {
                        if (isTimer) {
                            sendBroadcast(
                                Intent(this, AlarmReceiver::class.java).apply {
                                    action = AlarmReceiver.ACTION_REPEAT_TIMER
                                    putExtra(AlarmReceiver.EXTRA_LABEL, label)
                                    putExtra(AlarmReceiver.EXTRA_SOUND_URI, soundUri)
                                    putExtra(AlarmReceiver.EXTRA_TIMER_DURATION_MS, timerDurationMs)
                                }
                            )
                        } else {
                            sendBroadcast(
                                Intent(this, AlarmReceiver::class.java).apply {
                                    action = AlarmReceiver.ACTION_SNOOZE
                                    putExtra(AlarmReceiver.EXTRA_ID, alarmId)
                                    putExtra(AlarmReceiver.EXTRA_LABEL, label)
                                    putExtra(AlarmReceiver.EXTRA_SOUND_URI, soundUri)
                                    putExtra(AlarmReceiver.EXTRA_IS_SLEEP_ALARM, isSleepAlarm)
                                }
                            )
                        }
                        finish()
                    },
                    onStop = {
                        AlarmRingingService.stop(this)
                        finish()
                    }
                )
            }
        }
    }

    private fun configureLockScreenWake() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun RingingScreen(
    label: String,
    isTimer: Boolean,
    showPrimaryAction: Boolean,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    onStop: () -> Unit
) {
    var currentTimeText by remember {
        mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm")))
    }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeText = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm"))
            delay(1000L)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ringPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1F1200),
                        IosColors.Black,
                        IosColors.Black
                    )
                )
            )
            .padding(horizontal = 32.dp, vertical = 56.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (isTimer) Icons.Default.Timelapse else Icons.Default.Alarm,
                contentDescription = null,
                tint = IosColors.Orange,
                modifier = Modifier
                    .size(44.dp)
                    .alpha(pulseAlpha)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = currentTimeText,
                color = Color.White,
                fontSize = 84.sp,
                fontWeight = FontWeight.Thin,
                style = TextStyle(fontFeatureSettings = "tnum"),
                letterSpacing = (-2).sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (isTimer) "Timer Done" else "Alarm",
                color = IosColors.LabelSecondary,
                fontSize = 17.sp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (showPrimaryAction) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .clip(RoundedCornerShape(31.dp))
                        .background(IosColors.Orange)
                        .clickable(onClick = onPrimaryAction),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = primaryActionLabel,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(IosColors.SurfaceElevated)
                    .clickable(onClick = onStop),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Stop",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
