package com.appleclock.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.appleclock.android.service.AlarmCalculator
import com.appleclock.android.ui.ClockViewModel
import com.appleclock.android.ui.alarms.AlarmsScreen
import com.appleclock.android.ui.components.IosDivider
import com.appleclock.android.ui.components.IosToastPill
import com.appleclock.android.ui.stopwatch.StopwatchScreen
import com.appleclock.android.ui.theme.AppleClockTheme
import com.appleclock.android.ui.theme.IosColors
import com.appleclock.android.ui.timers.TimersScreen
import com.appleclock.android.ui.worldclock.WorldClockScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: ClockViewModel by viewModels()
    private var requestedTab by mutableIntStateOf(1) // Default to Alarms tab (classic Clock launch)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled gracefully if granted or denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        handleIntentTab(intent)
        requestNotificationPermissionIfNeeded()

        setContent {
            AppleClockTheme {
                AppleClockApp(
                    viewModel = viewModel,
                    selectedTab = requestedTab,
                    onSelectTab = { requestedTab = it }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentTab(intent)
    }

    private fun handleIntentTab(intent: Intent?) {
        val tab = intent?.getIntExtra(EXTRA_OPEN_TAB, -1) ?: -1
        if (tab in 0..3) {
            requestedTab = tab
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

private data class ClockTab(
    val title: String,
    val icon: ImageVector
)

@Composable
private fun AppleClockApp(
    viewModel: ClockViewModel,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val worldCities by viewModel.worldCities.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val sleepSchedule by viewModel.sleepSchedule.collectAsStateWithLifecycle()
    val stopwatchState by viewModel.stopwatch.collectAsStateWithLifecycle()
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val recentTimers by viewModel.recentTimers.collectAsStateWithLifecycle()
    val nowEpochMs by viewModel.nowEpochMs.collectAsStateWithLifecycle()

    var toastEvent by remember { mutableStateOf<Pair<Long, String>?>(null) }

    LaunchedEffect(toastEvent?.first) {
        if (toastEvent != null) {
            delay(2800L)
            toastEvent = null
        }
    }

    fun showToast(message: String) {
        toastEvent = System.currentTimeMillis() to message
    }

    val tabs = remember {
        listOf(
            ClockTab("World Clock", Icons.Default.Language),
            ClockTab("Alarms", Icons.Default.Alarm),
            ClockTab("Stopwatch", Icons.Default.Timer),
            ClockTab("Timers", Icons.Default.Timelapse)
        )
    }

    Scaffold(
        containerColor = IosColors.Black,
        bottomBar = {
            IosBottomTabBar(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelect = onSelectTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IosColors.Black)
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
                        durationMillis = 220,
                        easing = FastOutSlowInEasing
                    )
                    val fadeSpec = tween<Float>(durationMillis = 200)
                    val enterSlide = slideInHorizontally(animationSpec = slideSpec) { width ->
                        if (forward) width / 12 else -width / 12
                    }
                    val exitSlide = slideOutHorizontally(animationSpec = slideSpec) { width ->
                        if (forward) -width / 12 else width / 12
                    }
                    (enterSlide + fadeIn(animationSpec = fadeSpec))
                        .togetherWith(exitSlide + fadeOut(animationSpec = fadeSpec))
                },
                label = "clockTabTransition",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    0 -> WorldClockScreen(
                        cities = worldCities,
                        nowEpochMs = nowEpochMs,
                        onAddCity = viewModel::addWorldCity,
                        onRemoveCity = viewModel::removeWorldCity,
                        onMoveCity = viewModel::moveWorldCity
                    )

                    1 -> AlarmsScreen(
                        alarms = alarms,
                        sleepSchedule = sleepSchedule,
                        onToggleAlarm = { alarmId, enabled ->
                            viewModel.toggleAlarm(alarmId, enabled)
                            if (enabled) {
                                val target = alarms.firstOrNull { it.id == alarmId }
                                if (target != null) {
                                    val triggerAt = AlarmCalculator.nextTriggerEpochMillis(target)
                                    showToast(AlarmCalculator.formatTimeUntilAlarm(triggerAt))
                                }
                            }
                        },
                        onSaveAlarm = { saved ->
                            viewModel.saveAlarm(saved)
                            if (saved.enabled) {
                                val triggerAt = AlarmCalculator.nextTriggerEpochMillis(saved)
                                showToast(AlarmCalculator.formatTimeUntilAlarm(triggerAt))
                            }
                        },
                        onDeleteAlarm = viewModel::deleteAlarm,
                        onUpdateSleepSchedule = { updated ->
                            viewModel.updateSleepSchedule(updated)
                            if (updated.enabled) {
                                val triggerAt = AlarmCalculator.nextSleepWakeTriggerEpochMillis(updated)
                                showToast(AlarmCalculator.formatTimeUntilAlarm(triggerAt))
                            }
                        }
                    )

                    2 -> StopwatchScreen(
                        state = stopwatchState,
                        onStartStop = viewModel::toggleStopwatchStartStop,
                        onLapOrReset = viewModel::lapOrResetStopwatch
                    )

                    3 -> TimersScreen(
                        timers = timers,
                        recentTimers = recentTimers,
                        nowEpochMs = nowEpochMs,
                        onStartTimer = viewModel::startNewTimer,
                        onPauseOrResume = viewModel::pauseOrResumeTimer,
                        onCancelTimer = viewModel::cancelTimer,
                        onRemoveRecent = viewModel::removeRecentTimer
                    )
                }
            }

            // Floating iOS-style toast pill above the bottom tab bar
            IosToastPill(
                message = toastEvent?.second,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun IosBottomTabBar(
    tabs: List<ClockTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(IosColors.TabBarBackground)
            .navigationBarsPadding()
    ) {
        IosDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val color by animateColorAsState(
                    targetValue = if (selected) IosColors.Orange else IosColors.LabelSecondary,
                    animationSpec = tween(durationMillis = 180),
                    label = "tabColor"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "tabIconScale"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.title,
                        tint = color,
                        modifier = Modifier
                            .size(25.dp)
                            .scale(iconScale)
                    )
                    Text(
                        text = tab.title,
                        color = color,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
