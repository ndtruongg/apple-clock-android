package com.appleclock.android.ui.stopwatch

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.appleclock.android.service.StopwatchUiState
import com.appleclock.android.ui.ClockViewModel
import com.appleclock.android.ui.components.HyperIslandPermissionBanner
import com.appleclock.android.ui.components.IosButtonStyle
import com.appleclock.android.ui.components.IosCircularButton
import com.appleclock.android.ui.components.IosDivider
import com.appleclock.android.ui.theme.IosColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StopwatchScreen(
    state: StopwatchUiState,
    onStartStop: () -> Unit,
    onLapOrReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IosColors.Black)
            .padding(top = 8.dp)
    ) {
        HyperIslandPermissionBanner()

        // Swipeable Digital / Analog faces (exact Apple Clock signature)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
        ) { page ->
            if (page == 0) {
                DigitalStopwatchFace(totalMs = state.totalElapsedMs)
            } else {
                AnalogChronographFace(
                    totalMs = state.totalElapsedMs,
                    currentLapMs = state.currentLapElapsedMs,
                    showLapHand = state.laps.isNotEmpty()
                )
            }
        }

        // Action Buttons + Page Dots (centered between the two circular buttons like iOS)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftLabel = if (!state.isRunning && state.totalElapsedMs > 0L) "Reset" else "Lap"
            val leftEnabled = state.isRunning || state.totalElapsedMs > 0L

            IosCircularButton(
                text = leftLabel,
                style = IosButtonStyle.Secondary,
                enabled = leftEnabled,
                onClick = onLapOrReset
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(2) { index ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == index) Color.White
                                else IosColors.LabelTertiary
                            )
                    )
                }
            }

            IosCircularButton(
                text = if (state.isRunning) "Stop" else "Start",
                style = if (state.isRunning) IosButtonStyle.Stop else IosButtonStyle.Start,
                onClick = onStartStop
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        IosDivider(startIndent = 16.dp)

        // Laps List
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (state.totalElapsedMs > 0L || state.isRunning) {
                item(key = "current_lap") {
                    LapRow(
                        lapNumber = state.laps.size + 1,
                        durationMs = state.currentLapElapsedMs,
                        color = Color.White
                    )
                    IosDivider(startIndent = 16.dp)
                }
            }

            items(state.laps, key = { it.lapNumber }) { lap ->
                val lapColor = when (lap.lapNumber) {
                    state.fastestLapNumber -> IosColors.Green
                    state.slowestLapNumber -> IosColors.Red
                    else -> Color.White
                }
                LapRow(
                    lapNumber = lap.lapNumber,
                    durationMs = lap.lapDurationMs,
                    color = lapColor
                )
                IosDivider(startIndent = 16.dp)
            }
        }
    }
}

@Composable
private fun DigitalStopwatchFace(totalMs: Long) {
    val formatted = ClockViewModel.formatStopwatchTime(totalMs)
    val fontSize = if (formatted.length > 8) 60.sp else 80.sp

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = formatted,
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.Thin,
            textAlign = TextAlign.Center,
            style = TextStyle(fontFeatureSettings = "tnum"),
            letterSpacing = (-2).sp
        )
    }
}

@Composable
private fun AnalogChronographFace(
    totalMs: Long,
    currentLapMs: Long,
    showLapHand: Boolean
) {
    val formatted = ClockViewModel.formatStopwatchTime(totalMs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(296.dp)
                .aspectRatio(1f)
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // 240 tick marks (60 seconds * 4 quarter ticks)
            for (i in 0 until 240) {
                val angleRad = Math.toRadians(i * 1.5 - 90.0)
                val isFiveSec = i % 20 == 0
                val isOneSec = i % 4 == 0
                val tickLength = when {
                    isFiveSec -> radius * 0.11f
                    isOneSec -> radius * 0.085f
                    else -> radius * 0.05f
                }
                val tickWidth = when {
                    isFiveSec -> 3.0f
                    isOneSec -> 2.2f
                    else -> 1.4f
                }
                val tickColor = if (isFiveSec) Color.White else Color(0xFF5A5A5E)

                val outer = radius * 0.96f
                val inner = outer - tickLength
                drawLine(
                    color = tickColor,
                    start = Offset(
                        center.x + (cos(angleRad) * inner).toFloat(),
                        center.y + (sin(angleRad) * inner).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(angleRad) * outer).toFloat(),
                        center.y + (sin(angleRad) * outer).toFloat()
                    ),
                    strokeWidth = tickWidth
                )
            }

            // Main numerals 5..60
            val numeralPaint = Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = radius * 0.15f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val numeralRadius = radius * 0.74f
            for (n in 1..12) {
                val value = n * 5
                val angleRad = Math.toRadians(n * 30.0 - 90.0)
                val x = center.x + (cos(angleRad) * numeralRadius).toFloat()
                val y = center.y + (sin(angleRad) * numeralRadius).toFloat() -
                    (numeralPaint.descent() + numeralPaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(value.toString(), x, y, numeralPaint)
            }

            // Top 30-minute sub-dial
            val subCenter = Offset(center.x, center.y - radius * 0.34f)
            val subRadius = radius * 0.21f
            for (i in 0 until 60) {
                val angleRad = Math.toRadians(i * 6.0 - 90.0)
                val isMajor = i % 10 == 0
                val isMedium = i % 2 == 0
                val len = if (isMajor) subRadius * 0.22f else if (isMedium) subRadius * 0.14f else subRadius * 0.09f
                drawLine(
                    color = if (isMajor) Color.White else Color(0xFF5A5A5E),
                    start = Offset(
                        subCenter.x + (cos(angleRad) * (subRadius - len)).toFloat(),
                        subCenter.y + (sin(angleRad) * (subRadius - len)).toFloat()
                    ),
                    end = Offset(
                        subCenter.x + (cos(angleRad) * subRadius).toFloat(),
                        subCenter.y + (sin(angleRad) * subRadius).toFloat()
                    ),
                    strokeWidth = if (isMajor) 2.2f else 1.2f
                )
            }

            val subNumPaint = Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = subRadius * 0.34f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            for (v in listOf(5, 10, 15, 20, 25, 30)) {
                val angleRad = Math.toRadians((v / 30.0) * 360.0 - 90.0)
                val sx = subCenter.x + (cos(angleRad) * subRadius * 0.62f).toFloat()
                val sy = subCenter.y + (sin(angleRad) * subRadius * 0.62f).toFloat() -
                    (subNumPaint.descent() + subNumPaint.ascent()) / 2f
                drawContext.canvas.nativeCanvas.drawText(v.toString(), sx, sy, subNumPaint)
            }

            // Sub-dial orange minute hand (0..30 minutes)
            val minutesFraction = (totalMs / 60_000.0) % 30.0
            val subAngle = Math.toRadians((minutesFraction / 30.0) * 360.0 - 90.0)
            drawLine(
                color = IosColors.Orange,
                start = subCenter,
                end = Offset(
                    subCenter.x + (cos(subAngle) * subRadius * 0.88f).toFloat(),
                    subCenter.y + (sin(subAngle) * subRadius * 0.88f).toFloat()
                ),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            drawCircle(color = IosColors.Orange, radius = 4f, center = subCenter)

            // Digital readout inside lower dial (classic Apple Clock chronograph touch)
            val digitalPaint = Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = radius * 0.145f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
                fontFeatureSettings = "tnum"
            }
            drawContext.canvas.nativeCanvas.drawText(
                formatted,
                center.x,
                center.y + radius * 0.36f,
                digitalPaint
            )

            // Blue Lap hand (visible once a lap is recorded)
            if (showLapHand) {
                val lapSec = (currentLapMs / 1000.0) % 60.0
                val lapAngle = Math.toRadians(lapSec * 6.0 - 90.0)
                drawLine(
                    color = IosColors.Blue,
                    start = Offset(
                        center.x - (cos(lapAngle) * radius * 0.16f).toFloat(),
                        center.y - (sin(lapAngle) * radius * 0.16f).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(lapAngle) * radius * 0.94f).toFloat(),
                        center.y + (sin(lapAngle) * radius * 0.94f).toFloat()
                    ),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }

            // Main Orange Seconds Hand
            val sec = (totalMs / 1000.0) % 60.0
            val secAngle = Math.toRadians(sec * 6.0 - 90.0)
            drawLine(
                color = IosColors.Orange,
                start = Offset(
                    center.x - (cos(secAngle) * radius * 0.18f).toFloat(),
                    center.y - (sin(secAngle) * radius * 0.18f).toFloat()
                ),
                end = Offset(
                    center.x + (cos(secAngle) * radius * 0.96f).toFloat(),
                    center.y + (sin(secAngle) * radius * 0.96f).toFloat()
                ),
                strokeWidth = 3.0f,
                cap = StrokeCap.Round
            )

            // Center ring hub
            drawCircle(color = IosColors.Black, radius = 6.5f, center = center)
            drawCircle(
                color = IosColors.Orange,
                radius = 6.5f,
                center = center,
                style = Stroke(width = 3.2f)
            )
        }
    }
}

@Composable
private fun LapRow(
    lapNumber: Int,
    durationMs: Long,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Lap $lapNumber",
            color = color,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal
        )
        Text(
            text = ClockViewModel.formatStopwatchTime(durationMs),
            color = color,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
