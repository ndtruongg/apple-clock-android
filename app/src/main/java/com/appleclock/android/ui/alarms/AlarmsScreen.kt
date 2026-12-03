package com.appleclock.android.ui.alarms

import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appleclock.android.data.model.AlarmItem
import com.appleclock.android.data.model.SleepSchedule
import com.appleclock.android.data.model.SoundOption
import com.appleclock.android.service.AlarmCalculator
import com.appleclock.android.service.SoundCatalog
import com.appleclock.android.ui.components.IosDivider
import com.appleclock.android.ui.components.IosModalSheet
import com.appleclock.android.ui.components.IosSwitch
import com.appleclock.android.ui.components.IosWheelPicker
import com.appleclock.android.ui.components.IosWheelPickerBand
import com.appleclock.android.ui.theme.IosColors

private enum class AlarmEditorPage {
    Main,
    Repeat,
    Sound
}

private enum class SleepEditorPage {
    Main,
    Sound
}

@Composable
fun AlarmsScreen(
    alarms: List<AlarmItem>,
    sleepSchedule: SleepSchedule,
    onToggleAlarm: (Long, Boolean) -> Unit,
    onSaveAlarm: (AlarmItem) -> Unit,
    onDeleteAlarm: (Long) -> Unit,
    onUpdateSleepSchedule: (SleepSchedule) -> Unit,
    modifier: Modifier = Modifier
) {
    var isEditing by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var showAlarmEditor by remember { mutableStateOf(false) }
    var showSleepEditor by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IosColors.Black)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEditing) "Done" else "Edit",
                color = if (alarms.isEmpty()) IosColors.LabelTertiary else IosColors.Orange,
                fontSize = 17.sp,
                fontWeight = if (isEditing) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.clickable(enabled = alarms.isNotEmpty()) {
                    isEditing = !isEditing
                }
            )
            IconButton(
                onClick = {
                    editingAlarm = null
                    showAlarmEditor = true
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add alarm",
                    tint = IosColors.Orange,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Text(
            text = "Alarms",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            // Sleep | Wake Up section (signature Apple Clock section)
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bed,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Sleep | Wake Up",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IosDivider(startIndent = 16.dp)

                SleepWakeUpRow(
                    schedule = sleepSchedule,
                    onChangeClick = { showSleepEditor = true }
                )

                IosDivider(startIndent = 16.dp)
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "Other",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                IosDivider(startIndent = 16.dp)
            }

            if (alarms.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No Alarms",
                            color = IosColors.LabelSecondary,
                            fontSize = 18.sp
                        )
                    }
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    Column(modifier = Modifier.animateItem()) {
                        AlarmRow(
                            alarm = alarm,
                            isEditing = isEditing,
                            onToggle = { enabled -> onToggleAlarm(alarm.id, enabled) },
                            onClick = {
                                editingAlarm = alarm
                                showAlarmEditor = true
                            },
                            onDelete = { onDeleteAlarm(alarm.id) }
                        )
                        IosDivider(startIndent = 16.dp)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showAlarmEditor) {
        AlarmEditorSheet(
            initialAlarm = editingAlarm,
            onSave = { saved -> onSaveAlarm(saved) },
            onDelete = { id -> onDeleteAlarm(id) },
            onDismiss = { showAlarmEditor = false }
        )
    }

    if (showSleepEditor) {
        SleepScheduleEditorSheet(
            schedule = sleepSchedule,
            onSave = { updated -> onUpdateSleepSchedule(updated) },
            onDismiss = { showSleepEditor = false }
        )
    }
}

@Composable
private fun SleepWakeUpRow(
    schedule: SleepSchedule,
    onChangeClick: () -> Unit
) {
    val (wakeTime, wakePeriod) = AlarmCalculator.formatTime12Hour(schedule.wakeHour, schedule.wakeMinute)
    val repeatText = AlarmCalculator.formatRepeatSummary(schedule.activeDays)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onChangeClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (schedule.enabled) {
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = wakeTime,
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Light,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        letterSpacing = (-1).sp
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = wakePeriod,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.padding(bottom = 7.dp)
                    )
                }
                Text(
                    text = if (repeatText.isNotEmpty()) "Wake Up, $repeatText" else "Next Wake Up",
                    color = IosColors.LabelSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            Column {
                Text(
                    text = "No Alarm",
                    color = IosColors.LabelSecondary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = "Tap Change to set your wake-up alarm",
                    color = IosColors.LabelTertiary,
                    fontSize = 13.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(IosColors.SurfaceElevated)
                .clickable(onClick = onChangeClick)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = "CHANGE",
                color = IosColors.Orange,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AlarmRow(
    alarm: AlarmItem,
    isEditing: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val (timeText, periodText) = AlarmCalculator.formatTime12Hour(alarm.hour, alarm.minute)
    val repeatSummary = AlarmCalculator.formatRepeatSummary(alarm.repeatDays)
    val subtitle = buildString {
        append(alarm.label.ifBlank { "Alarm" })
        if (repeatSummary.isNotEmpty()) {
            append(", ")
            append(repeatSummary)
        }
    }
    val textColor = if (alarm.enabled) Color.White else IosColors.LabelSecondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = isEditing,
            enter = expandHorizontally() + fadeIn(),
            exit = shrinkHorizontally() + fadeOut()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(IosColors.Red)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Delete alarm",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    color = textColor,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    letterSpacing = (-1).sp
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = periodText,
                    color = textColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Text(
                text = subtitle,
                color = if (alarm.enabled) Color.White.copy(alpha = 0.85f) else IosColors.LabelSecondary,
                fontSize = 14.sp
            )
        }

        if (isEditing) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Edit alarm",
                tint = IosColors.LabelSecondary
            )
        } else {
            IosSwitch(
                checked = alarm.enabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
private fun AlarmEditorSheet(
    initialAlarm: AlarmItem?,
    onSave: (AlarmItem) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val initHour24 = initialAlarm?.hour ?: 7
    val initMinute = initialAlarm?.minute ?: 0
    val initIsPm = initHour24 >= 12
    val initHour12Index = ((if (initHour24 % 12 == 0) 12 else initHour24 % 12) - 1)

    var hour12Index by remember { mutableIntStateOf(initHour12Index) } // 0..11 -> 1..12
    var minuteIndex by remember { mutableIntStateOf(initMinute) } // 0..59
    var periodIndex by remember { mutableIntStateOf(if (initIsPm) 1 else 0) } // 0=AM, 1=PM
    var repeatDays by remember { mutableStateOf(initialAlarm?.repeatDays ?: emptySet()) }
    var label by remember { mutableStateOf(initialAlarm?.label ?: "Alarm") }
    var soundUri by remember { mutableStateOf(initialAlarm?.soundUri) }
    var soundTitle by remember { mutableStateOf(initialAlarm?.soundTitle ?: "Default Alarm") }
    var snoozeEnabled by remember { mutableStateOf(initialAlarm?.snoozeEnabled ?: true) }
    var currentPage by remember { mutableStateOf(AlarmEditorPage.Main) }

    val hours12 = remember { (1..12).map { it.toString() } }
    val minutes = remember { (0..59).map { String.format("%02d", it) } }
    val periods = remember { listOf("AM", "PM") }

    IosModalSheet(
        onDismissRequest = onDismiss,
        heightFraction = 0.92f
    ) { dismissSheet ->
        BackHandler(enabled = currentPage != AlarmEditorPage.Main) {
            currentPage = AlarmEditorPage.Main
        }

        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                if (targetState != AlarmEditorPage.Main) {
                    slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 }
                } else {
                    slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it }
                }
            },
            label = "alarmEditorNavigation",
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                AlarmEditorPage.Main -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Pinned Header (never scrolls off or overlaps status bar)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                color = IosColors.Orange,
                                fontSize = 17.sp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .clickable(onClick = dismissSheet)
                            )
                            Text(
                                text = if (initialAlarm == null) "Add Alarm" else "Edit Alarm",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Text(
                                text = "Save",
                                color = IosColors.Orange,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .clickable {
                                        val hour12 = hour12Index + 1
                                        val hour24 = when {
                                            periodIndex == 0 && hour12 == 12 -> 0
                                            periodIndex == 1 && hour12 != 12 -> hour12 + 12
                                            else -> hour12
                                        }
                                        val item = AlarmItem(
                                            id = initialAlarm?.id ?: System.currentTimeMillis(),
                                            hour = hour24,
                                            minute = minuteIndex,
                                            label = label.ifBlank { "Alarm" },
                                            enabled = true,
                                            repeatDays = repeatDays,
                                            soundUri = soundUri,
                                            soundTitle = soundTitle,
                                            snoozeEnabled = snoozeEnabled
                                        )
                                        onSave(item)
                                        dismissSheet()
                                    }
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp)
                        ) {
                            // iOS Wheel Time Picker
                            IosWheelPickerBand(modifier = Modifier.padding(vertical = 8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 36.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    IosWheelPicker(
                                        items = hours12,
                                        selectedIndex = hour12Index,
                                        onSelectedIndexChange = { hour12Index = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IosWheelPicker(
                                        items = minutes,
                                        selectedIndex = minuteIndex,
                                        onSelectedIndexChange = { minuteIndex = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IosWheelPicker(
                                        items = periods,
                                        selectedIndex = periodIndex,
                                        onSelectedIndexChange = { periodIndex = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Grouped iOS settings card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(IosColors.SurfaceElevated)
                            ) {
                                // Repeat row -> navigates to Repeat sub-screen like Apple Clock
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { currentPage = AlarmEditorPage.Repeat }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "Repeat", color = Color.White, fontSize = 17.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = AlarmCalculator.formatRepeatSummary(repeatDays).ifEmpty { "Never" },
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

                                IosDivider(startIndent = 16.dp)

                                // Label row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "Label", color = Color.White, fontSize = 17.sp)
                                    Spacer(modifier = Modifier.width(16.dp))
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
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                IosDivider(startIndent = 16.dp)

                                // Sound row -> navigates to Sound sub-screen like Apple Clock
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { currentPage = AlarmEditorPage.Sound }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "Sound", color = Color.White, fontSize = 17.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = soundTitle,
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

                                IosDivider(startIndent = 16.dp)

                                // Snooze row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "Snooze", color = Color.White, fontSize = 17.sp)
                                    IosSwitch(
                                        checked = snoozeEnabled,
                                        onCheckedChange = { snoozeEnabled = it }
                                    )
                                }
                            }

                            if (initialAlarm != null) {
                                Spacer(modifier = Modifier.height(20.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(IosColors.SurfaceElevated)
                                        .clickable {
                                            onDelete(initialAlarm.id)
                                            dismissSheet()
                                        }
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Delete Alarm",
                                        color = IosColors.Red,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                AlarmEditorPage.Repeat -> {
                    RepeatSubScreen(
                        selectedDays = repeatDays,
                        onToggleDay = { dayVal ->
                            repeatDays = if (dayVal in repeatDays) {
                                repeatDays - dayVal
                            } else {
                                repeatDays + dayVal
                            }
                        },
                        onBack = { currentPage = AlarmEditorPage.Main }
                    )
                }

                AlarmEditorPage.Sound -> {
                    SoundSubScreen(
                        title = "Sound",
                        selectedSoundTitle = soundTitle,
                        selectedSoundUri = soundUri,
                        onSelect = { opt ->
                            soundTitle = opt.title
                            soundUri = opt.uri
                        },
                        onBack = { currentPage = AlarmEditorPage.Main }
                    )
                }
            }
        }
    }
}

@Composable
private fun RepeatSubScreen(
    selectedDays: Set<Int>,
    onToggleDay: (Int) -> Unit,
    onBack: () -> Unit
) {
    val appleDayOrder = remember { listOf(7, 1, 2, 3, 4, 5, 6) }

    Column(modifier = Modifier.fillMaxSize()) {
        // iOS Navigation Bar with "< Back" + centered "Repeat"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Back",
                    tint = IosColors.Orange,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "Back",
                    color = IosColors.Orange,
                    fontSize = 17.sp
                )
            }

            Text(
                text = "Repeat",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(IosColors.SurfaceElevated)
        ) {
            appleDayOrder.forEachIndexed { idx, dayVal ->
                val selected = dayVal in selectedDays
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDay(dayVal) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AlarmCalculator.fullRepeatDayName(dayVal),
                        color = Color.White,
                        fontSize = 17.sp
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = IosColors.Orange,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (idx < appleDayOrder.lastIndex) {
                    IosDivider(startIndent = 16.dp)
                }
            }
        }
    }
}

@Composable
private fun SoundSubScreen(
    title: String,
    selectedSoundTitle: String,
    selectedSoundUri: String?,
    onSelect: (SoundOption) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sounds = remember { SoundCatalog.loadAlarmSounds(context, includeStopPlaying = false) }
    var previewRingtone by remember { mutableStateOf<Ringtone?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            previewRingtone?.runCatching { stop() }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clickable {
                        previewRingtone?.runCatching { stop() }
                        onBack()
                    }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = "Back",
                    tint = IosColors.Orange,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "Back",
                    color = IosColors.Orange,
                    fontSize = 17.sp
                )
            }

            Text(
                text = title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(IosColors.SurfaceElevated)
        ) {
            items(sounds) { option ->
                val isSelected = option.uri == selectedSoundUri || option.title == selectedSoundTitle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            previewRingtone?.runCatching { stop() }
                            if (option.uri != null) {
                                runCatching {
                                    val ringtone = RingtoneManager.getRingtone(
                                        context,
                                        Uri.parse(option.uri)
                                    )
                                    ringtone.play()
                                    previewRingtone = ringtone
                                }
                            }
                            onSelect(option)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = option.title,
                        color = Color.White,
                        fontSize = 17.sp
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = IosColors.Orange,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IosDivider(startIndent = 16.dp)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SleepScheduleEditorSheet(
    schedule: SleepSchedule,
    onSave: (SleepSchedule) -> Unit,
    onDismiss: () -> Unit
) {
    var enabled by remember { mutableStateOf(schedule.enabled) }
    val initIsPm = schedule.wakeHour >= 12
    var hour12Index by remember {
        mutableIntStateOf(((if (schedule.wakeHour % 12 == 0) 12 else schedule.wakeHour % 12) - 1))
    }
    var minuteIndex by remember { mutableIntStateOf(schedule.wakeMinute) }
    var periodIndex by remember { mutableIntStateOf(if (initIsPm) 1 else 0) }
    var activeDays by remember { mutableStateOf(schedule.activeDays) }
    var snoozeEnabled by remember { mutableStateOf(schedule.snoozeEnabled) }
    var soundUri by remember { mutableStateOf(schedule.soundUri) }
    var soundTitle by remember { mutableStateOf(schedule.soundTitle) }
    var currentPage by remember { mutableStateOf(SleepEditorPage.Main) }

    val hours12 = remember { (1..12).map { it.toString() } }
    val minutes = remember { (0..59).map { String.format("%02d", it) } }
    val periods = remember { listOf("AM", "PM") }

    IosModalSheet(
        onDismissRequest = onDismiss,
        heightFraction = 0.92f
    ) { dismissSheet ->
        BackHandler(enabled = currentPage != SleepEditorPage.Main) {
            currentPage = SleepEditorPage.Main
        }

        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                if (targetState != SleepEditorPage.Main) {
                    slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 }
                } else {
                    slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it }
                }
            },
            label = "sleepEditorNavigation",
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                SleepEditorPage.Main -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                color = IosColors.Orange,
                                fontSize = 17.sp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .clickable(onClick = dismissSheet)
                            )
                            Text(
                                text = "Wake Up Alarm",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Text(
                                text = "Done",
                                color = IosColors.Orange,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .clickable {
                                        val h12 = hour12Index + 1
                                        val h24 = when {
                                            periodIndex == 0 && h12 == 12 -> 0
                                            periodIndex == 1 && h12 != 12 -> h12 + 12
                                            else -> h12
                                        }
                                        onSave(
                                            schedule.copy(
                                                enabled = enabled,
                                                wakeHour = h24,
                                                wakeMinute = minuteIndex,
                                                activeDays = activeDays,
                                                soundUri = soundUri,
                                                soundTitle = soundTitle,
                                                snoozeEnabled = snoozeEnabled
                                            )
                                        )
                                        dismissSheet()
                                    }
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp)
                        ) {
                            IosWheelPickerBand(modifier = Modifier.padding(vertical = 8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 36.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    IosWheelPicker(
                                        items = hours12,
                                        selectedIndex = hour12Index,
                                        onSelectedIndexChange = { hour12Index = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IosWheelPicker(
                                        items = minutes,
                                        selectedIndex = minuteIndex,
                                        onSelectedIndexChange = { minuteIndex = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IosWheelPicker(
                                        items = periods,
                                        selectedIndex = periodIndex,
                                        onSelectedIndexChange = { periodIndex = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Active Days circular pills (Apple Sleep style)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val days = listOf(7 to "S", 1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S")
                                days.forEach { (dayVal, letter) ->
                                    val selected = dayVal in activeDays
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) IosColors.Orange else IosColors.SurfaceElevated)
                                            .clickable {
                                                activeDays = if (selected) activeDays - dayVal else activeDays + dayVal
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = letter,
                                            color = if (selected) Color.Black else Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(IosColors.SurfaceElevated)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "Wake Up Alarm", color = Color.White, fontSize = 17.sp)
                                    IosSwitch(checked = enabled, onCheckedChange = { enabled = it })
                                }

                                IosDivider(startIndent = 16.dp)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { currentPage = SleepEditorPage.Sound }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "Sounds & Haptics", color = Color.White, fontSize = 17.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = soundTitle, color = IosColors.LabelSecondary, fontSize = 17.sp)
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = IosColors.LabelSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                IosDivider(startIndent = 16.dp)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = "Snooze", color = Color.White, fontSize = 17.sp)
                                    IosSwitch(checked = snoozeEnabled, onCheckedChange = { snoozeEnabled = it })
                                }
                            }
                        }
                    }
                }

                SleepEditorPage.Sound -> {
                    SoundSubScreen(
                        title = "Wake Up Sound",
                        selectedSoundTitle = soundTitle,
                        selectedSoundUri = soundUri,
                        onSelect = { opt ->
                            soundTitle = opt.title
                            soundUri = opt.uri
                        },
                        onBack = { currentPage = SleepEditorPage.Main }
                    )
                }
            }
        }
    }
}
