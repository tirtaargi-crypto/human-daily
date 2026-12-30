package com.huly.feature.growth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.core.Habit
import com.huly.core.JournalEntry
import com.huly.domain.GrowthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class GrowthState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val habits: List<Habit> = emptyList(),
    val journal: List<JournalEntry> = emptyList(),
)

private const val SAVE_FAILED = "Gagal menyimpan. Coba lagi."

@HiltViewModel
class GrowthViewModel @Inject constructor(private val repository: GrowthRepository) : ViewModel() {
    val state: StateFlow<GrowthState> =
        combine(repository.habits, repository.journal) { habits, journal ->
            GrowthState(loading = false, habits = habits, journal = journal)
        }
            .catch { emit(GrowthState(loading = false, failed = true)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GrowthState())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun setCheck(id: Long, date: LocalDate, done: Boolean) {
        viewModelScope.launch {
            _message.value = null
            try {
                repository.setCheck(id, date, done)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = SAVE_FAILED
            }
        }
    }
}

data class HabitForm(
    val loading: Boolean = true,
    val name: String = "",
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val createdOn: LocalDate = LocalDate.now(),
    val busy: Boolean = false,
    val closed: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class HabitViewModel @Inject constructor(
    private val repository: GrowthRepository,
    saved: SavedStateHandle,
) : ViewModel() {
    val id: Long = saved["id"] ?: 0L
    private val _form = MutableStateFlow(HabitForm(loading = id != 0L))
    val form = _form.asStateFlow()

    /** The saved habit with its ticks; null for a new one. */
    val stored: StateFlow<Habit?> = repository.habits
        .map { habits -> habits.firstOrNull { it.id == id } }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        if (id != 0L) {
            viewModelScope.launch {
                val habit = runCatching { repository.habits.first().firstOrNull { it.id == id } }.getOrNull()
                _form.value = if (habit == null) {
                    HabitForm(loading = false, closed = true)
                } else {
                    HabitForm(loading = false, name = habit.name, days = habit.days, createdOn = habit.createdOn)
                }
            }
        }
    }

    fun change(transform: (HabitForm) -> HabitForm) = _form.update { transform(it).copy(error = null) }

    private fun finish(block: suspend () -> Unit) {
        if (_form.value.busy) return
        _form.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                block()
                _form.update { it.copy(closed = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _form.update { it.copy(busy = false, error = SAVE_FAILED) }
            }
        }
    }

    fun save() {
        val form = _form.value
        if (form.name.isBlank() || form.days.isEmpty()) return
        finish { repository.saveHabit(Habit(id, form.name, form.days, form.createdOn)) }
    }

    fun delete() = finish { repository.deleteHabit(id) }

    fun toggle(date: LocalDate) {
        val habit = stored.value ?: return
        viewModelScope.launch {
            try {
                repository.setCheck(id, date, date !in habit.checks)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _form.update { it.copy(error = SAVE_FAILED) }
            }
        }
    }
}

data class EntryState(
    /** Null while loading. */
    val entry: JournalEntry? = null,
    /** True when this day has something saved. */
    val saved: Boolean = false,
    val closed: Boolean = false,
    val error: String? = null,
)

/** The entry saves itself when the screen is left or the app goes to the background. */
@HiltViewModel
class EntryViewModel @Inject constructor(
    private val repository: GrowthRepository,
    handle: SavedStateHandle,
) : ViewModel() {
    private val day: LocalDate = LocalDate.ofEpochDay(handle["day"] ?: LocalDate.now().toEpochDay())
    private val mutex = Mutex()
    private var dirty = false
    private val _state = MutableStateFlow(EntryState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // If the journal cannot be read, never offer a blank page that would overwrite it.
            val all = runCatching { repository.journal.first() }.getOrNull()
            val found = all?.firstOrNull { it.date == day }
            _state.value = if (all == null) {
                EntryState(closed = true)
            } else {
                EntryState(found ?: JournalEntry(day), saved = found != null)
            }
        }
    }

    fun change(transform: (JournalEntry) -> JournalEntry) {
        dirty = true
        _state.update { it.copy(entry = it.entry?.let(transform), error = null) }
    }

    /** An emptied entry is removed, and an empty one is never created. */
    private suspend fun store() = mutex.withLock {
        val entry = _state.value.entry ?: return@withLock
        if (!dirty) return@withLock
        dirty = false
        try {
            if (!entry.blank) {
                repository.saveEntry(entry)
                _state.update { it.copy(saved = true) }
            } else if (_state.value.saved) {
                repository.deleteEntry(day)
                _state.update { it.copy(saved = false) }
            }
        } catch (e: CancellationException) {
            dirty = true
            throw e
        } catch (e: Exception) {
            dirty = true
            _state.update { it.copy(error = SAVE_FAILED) }
        }
    }

    fun persist() {
        viewModelScope.launch { store() }
    }

    fun close() {
        // A second press after a failed save leaves anyway, so the screen is never a trap.
        if (_state.value.error != null) {
            _state.update { it.copy(closed = true) }
            return
        }
        viewModelScope.launch {
            store()
            _state.update { it.copy(closed = it.error == null) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            try {
                mutex.withLock {
                    repository.deleteEntry(day)
                    dirty = false
                }
                _state.update { it.copy(closed = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = "Gagal menghapus") }
            }
        }
    }
}
