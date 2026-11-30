package com.appleclock.android.data

import android.content.Context
import android.content.SharedPreferences
import com.appleclock.android.data.model.AlarmItem
import com.appleclock.android.data.model.RecentTimer
import com.appleclock.android.data.model.SleepSchedule
import com.appleclock.android.data.model.TimerItem
import com.appleclock.android.data.model.TimerState
import com.appleclock.android.data.model.WorldCity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ClockRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _worldCities = MutableStateFlow(loadWorldCities())
    val worldCities: StateFlow<List<WorldCity>> = _worldCities.asStateFlow()

    private val _alarms = MutableStateFlow(loadAlarms())
    val alarms: StateFlow<List<AlarmItem>> = _alarms.asStateFlow()

    private val _sleepSchedule = MutableStateFlow(loadSleepSchedule())
    val sleepSchedule: StateFlow<SleepSchedule> = _sleepSchedule.asStateFlow()

    private val _timers = MutableStateFlow(loadTimers())
    val timers: StateFlow<List<TimerItem>> = _timers.asStateFlow()

    private val _recentTimers = MutableStateFlow(loadRecentTimers())
    val recentTimers: StateFlow<List<RecentTimer>> = _recentTimers.asStateFlow()

    // region World Clock
    private fun loadWorldCities(): List<WorldCity> {
        val raw = prefs.getString(KEY_WORLD_CITIES, null) ?: return WorldCityCatalog.defaultCities()
        return runCatching { json.decodeFromString<List<WorldCity>>(raw) }
            .getOrElse { WorldCityCatalog.defaultCities() }
    }

    private fun saveWorldCities(cities: List<WorldCity>) {
        _worldCities.value = cities
        prefs.edit().putString(KEY_WORLD_CITIES, json.encodeToString(cities)).apply()
    }

    fun addWorldCity(city: WorldCity) {
        if (_worldCities.value.any { it.id == city.id }) return
        saveWorldCities(_worldCities.value + city)
    }

    fun removeWorldCity(cityId: String) {
        saveWorldCities(_worldCities.value.filterNot { it.id == cityId })
    }

    fun moveWorldCity(fromIndex: Int, toIndex: Int) {
        val current = _worldCities.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        saveWorldCities(current)
    }
    // endregion

    // region Alarms & Sleep Schedule
    private fun loadAlarms(): List<AlarmItem> {
        val raw = prefs.getString(KEY_ALARMS, null) ?: return defaultAlarms()
        return runCatching { json.decodeFromString<List<AlarmItem>>(raw) }
            .getOrElse { defaultAlarms() }
    }

    private fun defaultAlarms(): List<AlarmItem> = listOf(
        AlarmItem(
            id = 1001L,
            hour = 6,
            minute = 30,
            label = "Morning Run",
            enabled = false,
            repeatDays = setOf(1, 3, 5)
        ),
        AlarmItem(
            id = 1002L,
            hour = 8,
            minute = 0,
            label = "Standup",
            enabled = false,
            repeatDays = setOf(1, 2, 3, 4, 5)
        )
    )

    private fun saveAlarms(list: List<AlarmItem>) {
        val sorted = list.sortedWith(compareBy<AlarmItem> { it.hour }.thenBy { it.minute }.thenBy { it.id })
        _alarms.value = sorted
        prefs.edit().putString(KEY_ALARMS, json.encodeToString(sorted)).apply()
    }

    fun upsertAlarm(alarm: AlarmItem): AlarmItem {
        val existing = _alarms.value
        val updated = if (existing.any { it.id == alarm.id }) {
            existing.map { if (it.id == alarm.id) alarm else it }
        } else {
            existing + alarm
        }
        saveAlarms(updated)
        return alarm
    }

    fun deleteAlarm(alarmId: Long) {
        saveAlarms(_alarms.value.filterNot { it.id == alarmId })
    }

    fun setAlarmEnabled(alarmId: Long, enabled: Boolean): AlarmItem? {
        var target: AlarmItem? = null
        val updated = _alarms.value.map {
            if (it.id == alarmId) {
                it.copy(enabled = enabled).also { modified -> target = modified }
            } else {
                it
            }
        }
        saveAlarms(updated)
        return target
    }

    fun getAlarmById(alarmId: Long): AlarmItem? = _alarms.value.firstOrNull { it.id == alarmId }

    private fun loadSleepSchedule(): SleepSchedule {
        val raw = prefs.getString(KEY_SLEEP_SCHEDULE, null) ?: return SleepSchedule()
        return runCatching { json.decodeFromString<SleepSchedule>(raw) }
            .getOrElse { SleepSchedule() }
    }

    fun updateSleepSchedule(schedule: SleepSchedule) {
        _sleepSchedule.value = schedule
        prefs.edit().putString(KEY_SLEEP_SCHEDULE, json.encodeToString(schedule)).apply()
    }
    // endregion

    // region Timers
    private fun loadTimers(): List<TimerItem> {
        val raw = prefs.getString(KEY_TIMERS, null) ?: return emptyList()
        val now = System.currentTimeMillis()
        return runCatching { json.decodeFromString<List<TimerItem>>(raw) }
            .getOrElse { emptyList() }
            .mapNotNull { timer ->
                if (timer.state == TimerState.RUNNING && timer.endTimeEpochMs != null && timer.endTimeEpochMs <= now) {
                    null // expired while process was dead
                } else {
                    timer
                }
            }
    }

    private fun saveTimers(list: List<TimerItem>) {
        _timers.value = list
        prefs.edit().putString(KEY_TIMERS, json.encodeToString(list)).apply()
    }

    fun addTimer(timer: TimerItem) {
        saveTimers(listOf(timer) + _timers.value)
        recordRecentTimer(
            RecentTimer(
                id = System.currentTimeMillis(),
                durationMs = timer.totalDurationMs,
                label = if (timer.label == "Timer") "" else timer.label,
                soundUri = timer.soundUri,
                soundTitle = timer.soundTitle,
                stopPlayingOnEnd = timer.stopPlayingOnEnd
            )
        )
    }

    fun updateTimer(timer: TimerItem) {
        saveTimers(_timers.value.map { if (it.id == timer.id) timer else it })
    }

    fun removeTimer(timerId: Long) {
        saveTimers(_timers.value.filterNot { it.id == timerId })
    }

    fun getTimerById(timerId: Long): TimerItem? = _timers.value.firstOrNull { it.id == timerId }

    private fun loadRecentTimers(): List<RecentTimer> {
        val raw = prefs.getString(KEY_RECENT_TIMERS, null) ?: return defaultRecentTimers()
        return runCatching { json.decodeFromString<List<RecentTimer>>(raw) }
            .getOrElse { defaultRecentTimers() }
    }

    private fun defaultRecentTimers(): List<RecentTimer> = listOf(
        RecentTimer(id = 1L, durationMs = 60_000L, label = ""),
        RecentTimer(id = 2L, durationMs = 5 * 60_000L, label = "Tea"),
        RecentTimer(id = 3L, durationMs = 10 * 60_000L, label = "Pasta"),
        RecentTimer(id = 4L, durationMs = 15 * 60_000L, label = ""),
        RecentTimer(id = 5L, durationMs = 25 * 60_000L, label = "Pomodoro")
    )

    private fun recordRecentTimer(recent: RecentTimer) {
        val deduped = _recentTimers.value.filterNot {
            it.durationMs == recent.durationMs && it.label == recent.label
        }
        val updated = (listOf(recent) + deduped).take(12)
        _recentTimers.value = updated
        prefs.edit().putString(KEY_RECENT_TIMERS, json.encodeToString(updated)).apply()
    }

    fun removeRecentTimer(recentId: Long) {
        val updated = _recentTimers.value.filterNot { it.id == recentId }
        _recentTimers.value = updated
        prefs.edit().putString(KEY_RECENT_TIMERS, json.encodeToString(updated)).apply()
    }
    // endregion

    companion object {
        private const val PREFS_NAME = "apple_clock_prefs"
        private const val KEY_WORLD_CITIES = "world_cities"
        private const val KEY_ALARMS = "alarms"
        private const val KEY_SLEEP_SCHEDULE = "sleep_schedule"
        private const val KEY_TIMERS = "timers"
        private const val KEY_RECENT_TIMERS = "recent_timers"
    }
}
