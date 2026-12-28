package com.huly.feature.health

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.core.Effort
import com.huly.core.Exercise
import com.huly.core.HealthProfile
import com.huly.core.PlannedExercise
import com.huly.core.WorkoutLog
import com.huly.core.alternatives
import com.huly.core.buildWorkout
import com.huly.domain.HealthRepository
import com.huly.domain.HealthSettings
import com.huly.domain.HealthSettingsRepository
import com.huly.domain.SleepLog
import com.huly.domain.WaterDay
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HealthState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val workouts: List<WorkoutLog> = emptyList(),
    val water: List<WaterDay> = emptyList(),
    val sleep: List<SleepLog> = emptyList(),
)

@HiltViewModel
class HealthViewModel @Inject constructor(
    private val repository: HealthRepository,
    private val settingsRepository: HealthSettingsRepository,
) : ViewModel() {
    val settings = settingsRepository.settings

    val state: StateFlow<HealthState> =
        combine(repository.workouts, repository.water, repository.sleep) { workouts, water, sleep ->
            HealthState(loading = false, workouts = workouts, water = water, sleep = sleep)
        }
            .catch { emit(HealthState(loading = false, failed = true)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HealthState())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            _message.value = null
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Gagal menyimpan"
            }
        }
    }

    fun update(transform: (HealthSettings) -> HealthSettings) = settingsRepository.update(transform)
    fun addWater(delta: Int) = write { repository.addWater(LocalDate.now(), delta) }
    fun saveSleep(log: SleepLog) = write { repository.saveSleep(log) }
    fun deleteSleep(date: LocalDate) = write { repository.deleteSleep(date) }
    fun deleteWorkout(id: Long) = write { repository.deleteWorkout(id) }
}

data class SessionState(
    val loading: Boolean = true,
    val items: List<PlannedExercise> = emptyList(),
    val index: Int = 0,
    val set: Int = 1,
    val resting: Boolean = false,
    /** Time left on the rest or timed-set clock. */
    val seconds: Int = 0,
    val running: Boolean = false,
    val doneSets: Int = 0,
    val doneExercises: Set<Int> = emptySet(),
    val finished: Boolean = false,
    val closed: Boolean = false,
    /** Goes up every time a clock reaches zero, so the screen can sound a cue. */
    val cue: Int = 0,
    val error: String? = null,
) {
    val current: PlannedExercise? get() = items.getOrNull(index)
}

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val repository: HealthRepository,
    settingsRepository: HealthSettingsRepository,
) : ViewModel() {
    private val profile = settingsRepository.settings.value.profile ?: HealthProfile()
    private val _state = MutableStateFlow(SessionState())
    val state = _state.asStateFlow()

    private var clock: Job? = null
    private var startedAt = 0L
    private var saving = false

    init {
        viewModelScope.launch {
            val history = runCatching { repository.workouts.first() }.getOrDefault(emptyList())
            val items = buildWorkout(profile, history, LocalDate.now()).items
            startedAt = SystemClock.elapsedRealtime()
            _state.value = SessionState(loading = false, items = items, seconds = workSeconds(items.firstOrNull()))
        }
    }

    private fun workSeconds(item: PlannedExercise?): Int = if (item?.exercise?.timed == true) item.amount else 0

    /** Counts against the device clock, so the timer stays right even if a frame is late. */
    private fun runClock(seconds: Int, onEnd: () -> Unit) {
        clock?.cancel()
        val deadline = SystemClock.elapsedRealtime() + seconds * 1000L
        _state.update { it.copy(seconds = seconds, running = true) }
        clock = viewModelScope.launch {
            while (true) {
                val left = deadline - SystemClock.elapsedRealtime()
                if (left <= 0) break
                _state.update { it.copy(seconds = ((left + 999) / 1000).toInt()) }
                delay(200)
            }
            _state.update { it.copy(seconds = 0, running = false, cue = it.cue + 1) }
            onEnd()
        }
    }

    private fun stopClock() {
        clock?.cancel()
        clock = null
    }

    fun toggleTimer() {
        val state = _state.value
        if (state.running) {
            stopClock()
            _state.update { it.copy(running = false) }
        } else {
            runClock(state.seconds.takeIf { it > 0 } ?: workSeconds(state.current), ::completeSet)
        }
    }

    fun completeSet() {
        val state = _state.value
        val item = state.current ?: return
        if (state.resting || state.finished) return
        stopClock()
        val done = state.copy(
            doneSets = state.doneSets + 1,
            doneExercises = state.doneExercises + state.index,
            running = false,
        )
        val next = when {
            state.set < item.sets -> done.copy(set = state.set + 1)
            state.index < state.items.lastIndex -> done.copy(index = state.index + 1, set = 1)
            else -> null
        }
        if (next == null) {
            _state.value = done.copy(finished = true)
            return
        }
        _state.value = next.copy(resting = true)
        runClock(item.restSeconds, ::endRest)
    }

    fun endRest() {
        stopClock()
        _state.update { it.copy(resting = false, running = false, seconds = workSeconds(it.current)) }
    }

    fun skipExercise() {
        val state = _state.value
        stopClock()
        _state.value = if (state.index < state.items.lastIndex) {
            val index = state.index + 1
            state.copy(
                index = index, set = 1, resting = false, running = false,
                seconds = workSeconds(state.items[index]),
            )
        } else {
            state.copy(finished = true, running = false)
        }
    }

    fun options(): List<Exercise> {
        val current = _state.value.current ?: return emptyList()
        val planned = _state.value.items.map { it.exercise.id }.toSet()
        return alternatives(current.exercise, profile).filter { it.id !in planned }
    }

    fun swap(exercise: Exercise) {
        stopClock()
        _state.update { state ->
            val old = state.current ?: return@update state
            val amount = if (exercise.timed == old.exercise.timed) old.amount else if (exercise.timed) 30 else 10
            val item = old.copy(exercise = exercise, amount = amount)
            state.copy(
                items = state.items.toMutableList().also { it[state.index] = item },
                running = false,
                seconds = if (state.resting) 0 else workSeconds(item),
                resting = false,
            )
        }
    }

    /** Ends early. With nothing done there is nothing to rate. */
    fun end() {
        stopClock()
        _state.update { if (it.doneSets == 0) it.copy(closed = true) else it.copy(finished = true, running = false) }
    }

    fun save(effort: Effort) {
        val state = _state.value
        if (saving || state.doneSets == 0) return
        saving = true
        viewModelScope.launch {
            try {
                val minutes = ((SystemClock.elapsedRealtime() - startedAt) / 60_000).toInt().coerceIn(1, 240)
                repository.logWorkout(
                    WorkoutLog(0, LocalDate.now(), minutes, state.doneExercises.size, state.doneSets, effort),
                )
                _state.update { it.copy(closed = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                saving = false
                _state.update { it.copy(error = "Gagal menyimpan. Coba lagi.") }
            }
        }
    }
}
