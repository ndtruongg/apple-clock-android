package com.appleclock.android.service

import android.content.Context
import android.os.SystemClock
import com.appleclock.android.data.model.StopwatchLap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class StopwatchUiState(
    val isRunning: Boolean = false,
    val totalElapsedMs: Long = 0L,
    val currentLapElapsedMs: Long = 0L,
    val laps: List<StopwatchLap> = emptyList()
) {
    val fastestLapNumber: Int?
        get() = if (laps.size >= 2) laps.minByOrNull { it.lapDurationMs }?.lapNumber else null

    val slowestLapNumber: Int?
        get() = if (laps.size >= 2) laps.maxByOrNull { it.lapDurationMs }?.lapNumber else null

    val isActiveOrPaused: Boolean
        get() = isRunning || totalElapsedMs > 0L
}

/**
 * Application-scoped monotonic stopwatch engine shared between Compose UI and StopwatchForegroundService
 * so Hyper Island / notification actions (Lap, Stop, Resume, Reset) stay perfectly in sync.
 */
class StopwatchManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(StopwatchUiState())
    val state: StateFlow<StopwatchUiState> = _state.asStateFlow()

    private var startRealtimeMs: Long = 0L
    private var accumulatedTotalMs: Long = 0L
    private var accumulatedLapMs: Long = 0L
    private var tickJob: Job? = null

    /**
     * Epoch timestamp representing when the stopwatch effectively started (used for system chronometer
     * count-up in Android 16 Live Updates and Xiaomi Hyper Island).
     */
    fun effectiveStartEpochMs(nowEpochMs: Long = System.currentTimeMillis()): Long {
        return (nowEpochMs - currentTotalElapsedMs()).coerceAtMost(nowEpochMs)
    }

    fun currentTotalElapsedMs(): Long {
        return if (_state.value.isRunning) {
            val delta = (SystemClock.elapsedRealtime() - startRealtimeMs).coerceAtLeast(0L)
            accumulatedTotalMs + delta
        } else {
            accumulatedTotalMs
        }
    }

    fun toggleStartStop() {
        if (_state.value.isRunning) {
            pause()
        } else {
            start()
        }
    }

    fun start() {
        if (_state.value.isRunning) return
        startRealtimeMs = SystemClock.elapsedRealtime()
        _state.update { it.copy(isRunning = true) }
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val delta = (SystemClock.elapsedRealtime() - startRealtimeMs).coerceAtLeast(0L)
                _state.update {
                    it.copy(
                        totalElapsedMs = accumulatedTotalMs + delta,
                        currentLapElapsedMs = accumulatedLapMs + delta
                    )
                }
                delay(16L)
            }
        }
        StopwatchForegroundService.sync(appContext, active = true)
    }

    fun pause() {
        if (!_state.value.isRunning) return
        val delta = (SystemClock.elapsedRealtime() - startRealtimeMs).coerceAtLeast(0L)
        accumulatedTotalMs += delta
        accumulatedLapMs += delta
        tickJob?.cancel()
        tickJob = null
        _state.update {
            it.copy(
                isRunning = false,
                totalElapsedMs = accumulatedTotalMs,
                currentLapElapsedMs = accumulatedLapMs
            )
        }
        StopwatchForegroundService.sync(appContext, active = accumulatedTotalMs > 0L)
    }

    fun recordLap() {
        val current = _state.value
        if (!current.isRunning) return
        val nowRealtime = SystemClock.elapsedRealtime()
        val delta = (nowRealtime - startRealtimeMs).coerceAtLeast(0L)
        val totalAtLap = accumulatedTotalMs + delta
        val lapDuration = accumulatedLapMs + delta

        accumulatedTotalMs = totalAtLap
        accumulatedLapMs = 0L
        startRealtimeMs = nowRealtime

        val newLap = StopwatchLap(
            lapNumber = current.laps.size + 1,
            lapDurationMs = lapDuration,
            totalDurationMs = totalAtLap
        )
        _state.update {
            it.copy(
                totalElapsedMs = totalAtLap,
                currentLapElapsedMs = 0L,
                laps = listOf(newLap) + it.laps
            )
        }
        StopwatchForegroundService.sync(appContext, active = true)
    }

    fun reset() {
        tickJob?.cancel()
        tickJob = null
        accumulatedTotalMs = 0L
        accumulatedLapMs = 0L
        startRealtimeMs = 0L
        _state.value = StopwatchUiState()
        StopwatchForegroundService.sync(appContext, active = false)
    }

    fun lapOrReset() {
        if (_state.value.isRunning) {
            recordLap()
        } else if (_state.value.totalElapsedMs > 0L) {
            reset()
        }
    }
}
