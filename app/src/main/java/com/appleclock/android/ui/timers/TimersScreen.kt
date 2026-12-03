package com.appleclock.android.ui.timers

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appleclock.android.data.model.RecentTimer
import com.appleclock.android.data.model.TimerItem
import com.appleclock.android.data.model.TimerState
import com.appleclock.android.service.TimerForegroundService
import com.appleclock.android.ui.components.HyperIslandPermissionBanner
import com.appleclock.android.ui.components.IosButtonStyle
import com.appleclock.android.ui.components.IosCircularButton
import com.appleclock.android.ui.components.IosDivider
import com.appleclock.android.ui.components.IosSoundPickerSheet
import com.appleclock.android.ui.components.IosWheelPicker
import com.appleclock.android.ui.components.IosWheelPickerBand
import com.appleclock.android.ui.theme.IosColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TimersScreen(
    timers: List<TimerItem>,
    recentTimers: List<RecentTimer>,
    nowEpochMs: Long,
    onStartTimer: (durationMs: Long, label: String, soundUri: String?, soundTitle: String, stopPlaying: Boolean) -> Long?,
    onPauseOrResume: (Long) -> Unit,
    onCancelTimer: (Long) -> Unit,
    onRemoveRecent: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedHours by remember { mutableIntStateOf(0) }
    var selectedMinutes by remember { mutableIntStateOf(5) }
    var selectedSeconds by remember { mutableIntStateOf(0) }
    var label by remember { mutableStateOf("") }
    var soundUri by remember { mutableStateOf<String?>(null) }
    var soundTitle by remember { mutableStateOf("Default Alarm") }
    var stopPlayingOnEnd by remember { mutableStateOf(false) }
    var showSoundPicker by remember { mutableStateOf(false) }

    // Support iOS 17+ multiple concurrent timers: toggle between Setup view and Focused Active Ring view
    var focusedTimerId by remember { mutableStateOf<Long?>(null) }
    var forceSetupView by remember { mutableStateOf(false) }

    val activeFocusedTimer = timers.firstOrNull { it.id == focusedTimerId }
        ?: if (!forceSetupView) timers.firstOrNull() else null

    val hoursList = remember { (0..23).map { it.toString() } }
    val sixtyList = remember { (0..59).map { it.toString() } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IosColors.Black)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeFocusedTimer != null) {
                Text(
                    text = "Timers",
                    color = IosColors.Orange,
                    fontSize = 17.sp,
                    modifier = Modifier.clickable {
                        focusedTimerId = null
                        forceSetupView = true
                    }
                )
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }

            if (timers.isNotEmpty() && activeFocusedTimer != null) {
                IconButton(
                    onClick = {
                        focusedTimerId = null
                        forceSetupView = true
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New concurrent timer",
                        tint = IosColors.Orange,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(36.dp))
            }
        }

        AnimatedContent(
            targetState = activeFocusedTimer != null,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                    .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
            },
            label = "timerModeTransition",
            modifier = Modifier.weight(1f)
        ) { showingFocused ->
            if (showingFocused && activeFocusedTimer != null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    HyperIslandPermissionBanner()
                    // Focused Circular Countdown View (classic Apple Clock Timer screen)
                    FocusedTimerRingView(
                        timer = activeFocusedTimer,
                        otherTimers = timers.filter { it.id != activeFocusedTimer.id },
                        nowEpochMs = nowEpochMs,
                        onPauseOrResume = onPauseOrResume,
                        onCancel = { id ->
                            onCancelTimer(id)
                            if (id == activeFocusedTimer.id) {
                                focusedTimerId = null
                            }
                        },
                        onSelectTimer = { id -> focusedTimerId = id }
                    )
                }
            } else {
                // Setup + Active Timers List + Recents
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    Text(
                        text = "Timers",
                        color = Color.White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    HyperIslandPermissionBanner()

                    // 3-Column iOS Duration Wheel Picker
                    IosWheelPickerBand(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IosWheelPicker(
                                items = hoursList,
                                selectedIndex = selectedHours,
                                onSelectedIndexChange = { selectedHours = it },
                                unitLabel = "hours",
                                modifier = Modifier.weight(1f)
                            )
                            IosWheelPicker(
                                items = sixtyList,
                                selectedIndex = selectedMinutes,
                                onSelectedIndexChange = { selectedMinutes = it },
                                unitLabel = "min",
                                modifier = Modifier.weight(1f)
                            )
                            IosWheelPicker(
                                items = sixtyList,
                                selectedIndex = selectedSeconds,
                                onSelectedIndexChange = { selectedSeconds = it },
                                unitLabel = "sec",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val totalMs = ((selectedHours * 3600L) + (selectedMinutes * 60L) + selectedSeconds) * 1000L

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IosCircularButton(
                            text = "Cancel",
                            style = IosButtonStyle.Secondary,
                            enabled = false,
                            onClick = {}
                        )
                        IosCircularButton(
                            text = "Start",
                            style = IosButtonStyle.Start,
                            enabled = totalMs > 0L,
                            onClick = {
                                val newId = onStartTimer(
                                    totalMs,
                                    label,
                                    soundUri,
                                    soundTitle,
                                    stopPlayingOnEnd
                                )
                                if (newId != null) {
                                    focusedTimerId = newId
                                    forceSetupView = false
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Label & When Timer Ends Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(IosColors.Surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Label", color = Color.White, fontSize = 17.sp)
                            Spacer(modifier = Modifier.width(16.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                if (label.isEmpty()) {
                                    Text(
                                        text = "Timer",
                                        color = IosColors.LabelTertiary,
                                        fontSize = 17.sp
                                    )
                                }
                                BasicTextField(
                                    value = label,
                                    onValueChange = { label = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = IosColors.LabelSecondary,
                                        fontSize = 17.sp,
                                        textAlign = TextAlign.End
                                    ),
                                    cursorBrush = SolidColor(IosColors.Orange),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        IosDivider(startIndent = 16.dp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSoundPicker = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "When Timer Ends", color = Color.White, fontSize = 17.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (stopPlayingOnEnd) "Stop Playing" else soundTitle,
                                    color = IosColors.LabelSecondary,
                                    fontSize = 17.sp
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = IosColors.LabelSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Active concurrent timers section (if any running while in setup view)
                if (timers.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = "Active Timers",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        IosDivider(startIndent = 16.dp)
                    }
                    items(timers, key = { "active_${it.id}" }) { timer ->
                        Column(modifier = Modifier.animateItem()) {
                            CompactActiveTimerRow(
                                timer = timer,
                                nowEpochMs = nowEpochMs,
                                onClick = {
                                    focusedTimerId = timer.id
                                    forceSetupView = false
                                },
                                onPauseOrResume = { onPauseOrResume(timer.id) },
                                onCancel = { onCancelTimer(timer.id) }
                            )
                            IosDivider(startIndent = 16.dp)
                        }
                    }
                }

                // Recents Section (iOS 17+ signature feature)
                if (recentTimers.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = "Recents",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        IosDivider(startIndent = 16.dp)
                    }
                    items(recentTimers, key = { "recent_${it.id}" }) { recent ->
                        Column(modifier = Modifier.animateItem()) {
                            RecentTimerRow(
                                recent = recent,
                                onStart = {
                                    val newId = onStartTimer(
                                        recent.durationMs,
                                        recent.label,
                                        recent.soundUri,
                                        recent.soundTitle,
                                        recent.stopPlayingOnEnd
                                    )
                                    if (newId != null) {
                                        focusedTimerId = newId
                                        forceSetupView = false
                                    }
                                },
                                onRemove = { onRemoveRecent(recent.id) }
                            )
                            IosDivider(startIndent = 16.dp)
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(32.dp)) }
                }
            }
        }
    }

    if (showSoundPicker) {
        IosSoundPickerSheet(
            title = "When Timer Ends",
            selectedSoundTitle = if (stopPlayingOnEnd) "Stop Playing" else soundTitle,
            selectedSoundUri = soundUri,
            includeStopPlaying = true,
            onSelect = { opt ->
                soundTitle = opt.title
                soundUri = opt.uri
                stopPlayingOnEnd = opt.isStopPlaying
            },
            onDismiss = { showSoundPicker = false }
        )
    }
}

@Composable
private fun FocusedTimerRingView(
    timer: TimerItem,
    otherTimers: List<TimerItem>,
    nowEpochMs: Long,
    onPauseOrResume: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onSelectTimer: (Long) -> Unit
) {
    val remainingMs = timer.currentRemainingMs(nowEpochMs)
    val progress = if (timer.totalDurationMs > 0L) {
        (remainingMs.toFloat() / timer.totalDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val countdownText = TimerForegroundService.formatCountdown(remainingMs)
    val endTimeText = remember(timer.endTimeEpochMs, timer.state) {
        val end = timer.endTimeEpochMs
        if (end != null) {
            Instant.ofEpochMilli(end)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("h:mm a"))
        } else {
            val projectedEnd = System.currentTimeMillis() + remainingMs
            Instant.ofEpochMilli(projectedEnd)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("h:mm a"))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))

            // Circular Countdown Ring
            Box(
                modifier = Modifier.size(310.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(300.dp)) {
                    val strokeWidth = 8.dp.toPx()
                    val pad = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(pad, pad)

                    // Background track
                    drawArc(
                        color = IosColors.SurfaceElevated,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    // Orange remaining sweep (drains counterclockwise from 12 o'clock)
                    drawArc(
                        color = IosColors.Orange,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (timer.label.isNotBlank() && timer.label != "Timer") {
                        Text(
                            text = timer.label,
                            color = IosColors.LabelSecondary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Text(
                        text = countdownText,
                        color = Color.White,
                        fontSize = if (countdownText.length > 5) 56.sp else 70.sp,
                        fontWeight = FontWeight.Thin,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        letterSpacing = (-1.5).sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val endColor = if (timer.state == TimerState.RUNNING) {
                        IosColors.LabelSecondary
                    } else {
                        IosColors.LabelTertiary
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = endColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = endTimeText,
                            color = endColor,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IosCircularButton(
                    text = "Cancel",
                    style = IosButtonStyle.Secondary,
                    onClick = { onCancel(timer.id) }
                )

                val isRunning = timer.state == TimerState.RUNNING
                IosCircularButton(
                    text = if (isRunning) "Pause" else "Resume",
                    style = if (isRunning) IosButtonStyle.Pause else IosButtonStyle.Start,
                    onClick = { onPauseOrResume(timer.id) }
                )
            }
        }

        if (otherTimers.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = "Other Timers",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
                IosDivider(startIndent = 16.dp)
            }
            items(otherTimers, key = { it.id }) { other ->
                CompactActiveTimerRow(
                    timer = other,
                    nowEpochMs = nowEpochMs,
                    onClick = { onSelectTimer(other.id) },
                    onPauseOrResume = { onPauseOrResume(other.id) },
                    onCancel = { onCancel(other.id) }
                )
                IosDivider(startIndent = 16.dp)
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

@Composable
private fun CompactActiveTimerRow(
    timer: TimerItem,
    nowEpochMs: Long,
    onClick: () -> Unit,
    onPauseOrResume: () -> Unit,
    onCancel: () -> Unit
) {
    val remaining = timer.currentRemainingMs(nowEpochMs)
    val isRunning = timer.state == TimerState.RUNNING

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = TimerForegroundService.formatCountdown(remaining),
                color = if (isRunning) Color.White else IosColors.LabelSecondary,
                fontSize = 40.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = timer.label.ifBlank { "Timer" },
                color = IosColors.LabelSecondary,
                fontSize = 14.sp
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isRunning) IosColors.OrangeContainer else IosColors.GreenContainer)
                    .clickable(onClick = onPauseOrResume),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isRunning) "Pause" else "Resume",
                    tint = if (isRunning) IosColors.Orange else IosColors.Green,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(IosColors.SurfaceElevated)
                    .clickable(onClick = onCancel),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel timer",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RecentTimerRow(
    recent: RecentTimer,
    onStart: () -> Unit,
    onRemove: () -> Unit
) {
    val totalSeconds = (recent.durationMs / 1000L).coerceAtLeast(1L)
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L

    val durationDisplay = if (h > 0) {
        String.format("%d:%02d:%02d", h, m, s)
    } else {
        String.format("%02d:%02d", m, s)
    }
    val subtitle = buildString {
        if (recent.label.isNotBlank()) {
            append(recent.label)
            append(" · ")
        }
        if (h > 0) append("${h} hr ")
        if (m > 0) append("${m} min ")
        if (s > 0) append("${s} sec")
    }.trim()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onStart)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = durationDisplay,
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    color = IosColors.LabelSecondary,
                    fontSize = 14.sp
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove recent",
                    tint = IosColors.LabelTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(IosColors.GreenContainer)
                    .clickable(onClick = onStart),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Start recent timer",
                    tint = IosColors.Green,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
