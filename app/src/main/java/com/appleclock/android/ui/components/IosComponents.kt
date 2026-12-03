package com.appleclock.android.ui.components

import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appleclock.android.data.model.SoundOption
import com.appleclock.android.service.HyperIslandHelper
import com.appleclock.android.service.SoundCatalog
import com.appleclock.android.ui.theme.IosColors
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HyperIslandPermissionBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var canPostLive by remember { mutableStateOf(HyperIslandHelper.canPostLiveUpdates(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canPostLive = HyperIslandHelper.canPostLiveUpdates(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (canPostLive) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(IosColors.Surface)
            .clickable { HyperIslandHelper.openLiveUpdatesSettings(context) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Hyper Island / Live Updates",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Enable live notifications to display timers in Hyper Island",
                color = IosColors.LabelSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(IosColors.OrangeContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Enable",
                color = IosColors.Orange,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun IosDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent),
        thickness = 0.5.dp,
        color = IosColors.Separator
    )
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) IosColors.Green else IosColors.SwitchTrackOff,
        animationSpec = tween(durationMillis = 180),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = tween(durationMillis = 180),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

enum class IosButtonStyle {
    Start,
    Stop,
    Pause,
    Secondary
}

/**
 * Signature Apple Clock double-ring circular action button (80dp diameter)
 * with subtle iOS spring press-scale feedback.
 */
@Composable
fun IosCircularButton(
    text: String,
    style: IosButtonStyle,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp
) {
    val (fillColor, textColor) = when {
        !enabled -> IosColors.GrayButtonDisabled to IosColors.LabelTertiary
        style == IosButtonStyle.Start -> IosColors.GreenContainer to IosColors.Green
        style == IosButtonStyle.Stop -> IosColors.RedContainer to IosColors.Red
        style == IosButtonStyle.Pause -> IosColors.OrangeContainer to IosColors.Orange
        else -> IosColors.GrayButton to Color.White
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "circularBtnScale"
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .border(width = 1.5.dp, color = fillColor, shape = CircleShape)
            .padding(3.5.dp)
            .clip(CircleShape)
            .background(fillColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

/**
 * iOS-style vertical snapping wheel picker with translucent center selection band and haptic ticks.
 */
@Composable
fun IosWheelPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    unitLabel: String? = null,
    visibleCount: Int = 5,
    itemHeight: Dp = 40.dp
) {
    val halfVisible = visibleCount / 2
    val safeInitial = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitial)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(selectedIndex) {
        val clamped = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        if (listState.firstVisibleItemIndex != clamped && !listState.isScrollInProgress) {
            listState.scrollToItem(clamped)
        }
    }

    val centeredIndex by remember {
        derivedStateOf {
            val offset = listState.firstVisibleItemScrollOffset
            val idx = listState.firstVisibleItemIndex + if (offset > 20) 1 else 0
            idx.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling) {
                    val target = centeredIndex
                    if (target != selectedIndex) {
                        onSelectedIndexChange(target)
                    }
                }
            }
    }

    LaunchedEffect(listState) {
        snapshotFlow { centeredIndex }
            .distinctUntilChanged()
            .map { it }
            .collect { idx ->
                if (listState.isScrollInProgress) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectedIndexChange(idx)
                }
            }
    }

    val totalHeight = itemHeight * visibleCount

    Box(
        modifier = modifier.height(totalHeight),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight * halfVisible),
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            items(items.size) { index ->
                val distance = abs(index - centeredIndex)
                val alpha = when (distance) {
                    0 -> 1f
                    1 -> 0.50f
                    else -> 0.22f
                }
                val fontSize = when (distance) {
                    0 -> 23.sp
                    1 -> 19.sp
                    else -> 16.sp
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = items[index],
                            color = Color.White,
                            fontSize = fontSize,
                            fontWeight = if (distance == 0) FontWeight.Normal else FontWeight.Light,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .alpha(alpha)
                                .padding(end = if (unitLabel != null) 28.dp else 0.dp),
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }

        if (unitLabel != null) {
            Text(
                text = unitLabel,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 28.dp)
            )
        }
    }
}

/**
 * Container with the classic translucent iOS wheel highlight band across multiple side-by-side wheels.
 */
@Composable
fun IosWheelPickerBand(
    modifier: Modifier = Modifier,
    itemHeight: Dp = 40.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(itemHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(IosColors.SurfaceElevated.copy(alpha = 0.72f))
        )
        content()
    }
}

/**
 * Crisp Apple-style miniature analog clock dial (white face during daytime 6:00-17:59, dark at night).
 */
@Composable
fun AppleMiniAnalogClock(
    hour24: Int,
    minute: Int,
    second: Int,
    modifier: Modifier = Modifier
) {
    val isDaytime = hour24 in 6..17
    val dialColor = if (isDaytime) Color(0xFFF2F2F7) else Color(0xFF1C1C1E)
    val tickAndHandColor = if (isDaytime) Color.Black else Color.White

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(color = dialColor, radius = radius, center = center)

        // 12 hour ticks
        for (i in 0 until 12) {
            val angleRad = Math.toRadians(i * 30.0 - 90.0)
            val outer = radius * 0.88f
            val inner = radius * 0.74f
            drawLine(
                color = tickAndHandColor.copy(alpha = 0.75f),
                start = Offset(
                    center.x + (cos(angleRad) * inner).toFloat(),
                    center.y + (sin(angleRad) * inner).toFloat()
                ),
                end = Offset(
                    center.x + (cos(angleRad) * outer).toFloat(),
                    center.y + (sin(angleRad) * outer).toFloat()
                ),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
        }

        // Hour hand
        val hourAngle = Math.toRadians(((hour24 % 12) + minute / 60.0) * 30.0 - 90.0)
        drawLine(
            color = tickAndHandColor,
            start = center,
            end = Offset(
                center.x + (cos(hourAngle) * radius * 0.50f).toFloat(),
                center.y + (sin(hourAngle) * radius * 0.50f).toFloat()
            ),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )

        // Minute hand
        val minAngle = Math.toRadians((minute + second / 60.0) * 6.0 - 90.0)
        drawLine(
            color = tickAndHandColor,
            start = center,
            end = Offset(
                center.x + (cos(minAngle) * radius * 0.74f).toFloat(),
                center.y + (sin(minAngle) * radius * 0.74f).toFloat()
            ),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )

        // Orange second hand
        val secAngle = Math.toRadians(second * 6.0 - 90.0)
        drawLine(
            color = IosColors.Orange,
            start = Offset(
                center.x - (cos(secAngle) * radius * 0.16f).toFloat(),
                center.y - (sin(secAngle) * radius * 0.16f).toFloat()
            ),
            end = Offset(
                center.x + (cos(secAngle) * radius * 0.80f).toFloat(),
                center.y + (sin(secAngle) * radius * 0.80f).toFloat()
            ),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )

        drawCircle(color = IosColors.Orange, radius = 2.6f, center = center)
    }
}

/**
 * iOS-style floating pill toast for confirmations (e.g., time remaining until next alarm).
 */
@Composable
fun IosToastPill(
    message: String?,
    modifier: Modifier = Modifier
) {
    var displayedMessage by remember { mutableStateOf(message.orEmpty()) }
    if (message != null) {
        displayedMessage = message
    }

    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(animationSpec = tween(200)),
        exit = slideOutVertically(
            targetOffsetY = { it / 2 },
            animationSpec = tween(180, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(180)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .shadow(elevation = 12.dp, shape = RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xF0242426))
                .border(width = 0.75.dp, color = Color(0xFF3E3E42), shape = RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Alarm,
                contentDescription = null,
                tint = IosColors.Orange,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = displayedMessage,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * iOS-style bottom sheet modal with smooth slide-up / slide-down and scrim fade animations.
 * Respects status bar, navigation bar, and keyboard insets, and never intercepts vertical scrolling
 * or wheel-picker drags to dismiss accidentally.
 */
@Composable
fun IosModalSheet(
    onDismissRequest: () -> Unit,
    heightFraction: Float = 0.92f,
    content: @Composable (dismissAnimated: () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
    }

    val triggerDismiss: () -> Unit = remember(onDismissRequest) {
        {
            if (!isDismissing) {
                isDismissing = true
                visible = false
                scope.launch {
                    delay(230L)
                    onDismissRequest()
                }
            }
        }
    }

    Dialog(
        onDismissRequest = triggerDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Animated dark translucent scrim
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(animationSpec = tween(240)),
                exit = fadeOut(animationSpec = tween(210))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.58f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = triggerDismiss
                        )
                )
            }

            // Animated sliding iOS sheet
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                ),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 12.dp)
                        .fillMaxHeight(heightFraction)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .background(IosColors.SurfaceModal)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    content(triggerDismiss)
                }
            }
        }
    }
}

@Composable
fun IosSoundPickerSheet(
    title: String,
    selectedSoundTitle: String,
    selectedSoundUri: String?,
    includeStopPlaying: Boolean,
    onSelect: (SoundOption) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sounds = remember(includeStopPlaying) {
        SoundCatalog.loadAlarmSounds(context, includeStopPlaying = includeStopPlaying)
    }
    var previewRingtone by remember { mutableStateOf<Ringtone?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            previewRingtone?.runCatching { stop() }
        }
    }

    IosModalSheet(
        onDismissRequest = {
            previewRingtone?.runCatching { stop() }
            onDismiss()
        },
        heightFraction = 0.85f
    ) { dismissSheet ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cancel",
                    color = IosColors.Orange,
                    fontSize = 17.sp,
                    modifier = Modifier.clickable {
                        previewRingtone?.runCatching { stop() }
                        dismissSheet()
                    }
                )
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Done",
                    color = IosColors.Orange,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        previewRingtone?.runCatching { stop() }
                        dismissSheet()
                    }
                )
            }

            IosDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(IosColors.SurfaceElevated)
            ) {
                items(sounds) { option ->
                    val isSelected = if (option.isStopPlaying) {
                        selectedSoundTitle == "Stop Playing"
                    } else {
                        option.uri == selectedSoundUri || option.title == selectedSoundTitle
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                previewRingtone?.runCatching { stop() }
                                if (!option.isStopPlaying && option.uri != null) {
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
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
