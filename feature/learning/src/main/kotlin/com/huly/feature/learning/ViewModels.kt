package com.huly.feature.learning

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.core.Deck
import com.huly.core.Flashcard
import com.huly.core.FocusSession
import com.huly.core.Grade
import com.huly.core.Note
import com.huly.core.PomodoroConfig
import com.huly.core.dueCards
import com.huly.core.noteLabels
import com.huly.core.review
import com.huly.domain.LearningRepository
import com.huly.domain.PomodoroRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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

data class LearningState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val notes: List<Note> = emptyList(),
    val decks: List<Deck> = emptyList(),
    val sessions: List<FocusSession> = emptyList(),
)

private const val SAVE_FAILED = "Gagal menyimpan. Coba lagi."

/** Runs a write and reports a failure through [message]. */
private fun ViewModel.write(message: MutableStateFlow<String?>, block: suspend () -> Unit) {
    viewModelScope.launch {
        message.value = null
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message.value = SAVE_FAILED
        }
    }
}

@HiltViewModel
class LearningViewModel @Inject constructor(private val repository: LearningRepository) : ViewModel() {
    val state: StateFlow<LearningState> =
        combine(repository.notes, repository.decks, repository.sessions) { notes, decks, sessions ->
            LearningState(loading = false, notes = notes, decks = decks, sessions = sessions)
        }
            .catch { emit(LearningState(loading = false, failed = true)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LearningState())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun addDeck(name: String) = write(_message) { repository.saveDeck(0, name) }
}

data class NoteState(
    /** Null while an existing note is loading. */
    val note: Note? = null,
    val closed: Boolean = false,
    val error: String? = null,
)

/** The note saves itself when the screen is left or the app goes to the background. */
@HiltViewModel
class NoteViewModel @Inject constructor(
    private val repository: LearningRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val mutex = Mutex()
    private var dirty = false
    private val _state = MutableStateFlow(NoteState())
    val state = _state.asStateFlow()

    val labels: StateFlow<List<String>> = repository.notes.map(::noteLabels)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        val id: Long = saved["id"] ?: 0L
        viewModelScope.launch {
            val note = if (id == 0L) Note() else runCatching { repository.note(id) }.getOrNull()
            _state.value = if (note == null) NoteState(closed = true) else NoteState(note)
        }
    }

    fun change(transform: (Note) -> Note) {
        dirty = true
        _state.update { it.copy(note = it.note?.let(transform), error = null) }
    }

    /** An emptied note is removed, and a new empty one is never created. */
    private suspend fun store() = mutex.withLock {
        val note = _state.value.note ?: return@withLock
        if (!dirty) return@withLock
        dirty = false
        try {
            if (!note.blank) {
                keep(repository.saveNote(note))
            } else if (note.id != 0L) {
                repository.deleteNote(note.id)
                keep(0)
            }
        } catch (e: CancellationException) {
            dirty = true
            throw e
        } catch (e: Exception) {
            dirty = true
            _state.update { it.copy(error = SAVE_FAILED) }
        }
    }

    private fun keep(id: Long) {
        saved["id"] = id
        _state.update { it.copy(note = it.note?.copy(id = id)) }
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
                    _state.value.note?.takeIf { it.id != 0L }?.let { repository.deleteNote(it.id) }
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

data class DeckState(val deck: Deck? = null, val closed: Boolean = false)

@HiltViewModel
class DeckViewModel @Inject constructor(
    private val repository: LearningRepository,
    saved: SavedStateHandle,
) : ViewModel() {
    private val id: Long = saved["deck"] ?: 0L

    val state: StateFlow<DeckState> = repository.decks
        .map { decks -> decks.firstOrNull { it.id == id }.let { DeckState(it, closed = it == null) } }
        .catch { emit(DeckState(closed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DeckState())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun rename(name: String) = write(_message) { repository.saveDeck(id, name) }
    fun delete() = write(_message) { repository.deleteDeck(id) }
    fun saveCard(card: Flashcard) = write(_message) { repository.saveCard(id, card) }
    fun deleteCard(card: Flashcard) = write(_message) { repository.deleteCard(card.id) }
}

data class StudyState(
    val loading: Boolean = true,
    val name: String = "",
    val queue: List<Flashcard> = emptyList(),
    val total: Int = 0,
    val revealed: Boolean = false,
    /** Nothing was due, so this round leaves the schedule alone. */
    val practice: Boolean = false,
    val error: String? = null,
) {
    val remembered get() = total - queue.size
}

@HiltViewModel
class StudyViewModel @Inject constructor(
    private val repository: LearningRepository,
    saved: SavedStateHandle,
) : ViewModel() {
    private val id: Long = saved["deck"] ?: 0L
    private val today = LocalDate.now()
    private val _state = MutableStateFlow(StudyState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val deck = runCatching { repository.decks.first().firstOrNull { it.id == id } }.getOrNull()
            val due = dueCards(deck?.cards.orEmpty(), today)
            val queue = due.ifEmpty { deck?.cards.orEmpty().shuffled() }
            _state.value = StudyState(
                loading = false, name = deck?.name.orEmpty(), queue = queue, total = queue.size,
                practice = due.isEmpty() && queue.isNotEmpty(),
            )
        }
    }

    fun reveal() = _state.update { it.copy(revealed = true) }

    /** A forgotten card goes to the back of the queue until it is remembered. */
    fun grade(grade: Grade) {
        val current = _state.value
        val card = current.queue.firstOrNull() ?: return
        if (!current.revealed) return
        val next = review(card, grade, today)
        val rest = current.queue.drop(1)
        _state.value = current.copy(
            queue = if (grade == Grade.AGAIN) rest + next else rest,
            revealed = false,
            error = null,
        )
        if (current.practice) return
        viewModelScope.launch {
            try {
                repository.schedule(next)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = "Jadwal kartu gagal disimpan") }
            }
        }
    }
}

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val timer: PomodoroRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    val state = timer.state

    private fun now() = System.currentTimeMillis()

    fun start() {
        timer.update { it.start(now()) }
        PomodoroAlarm.refresh(context)
    }

    fun pause() {
        // A phase whose time is already up is finished by the refresh, not paused at zero.
        timer.update { if (it.isDue(now())) it else it.pause(now()) }
        PomodoroAlarm.refresh(context)
    }

    fun reset() {
        timer.update { it.reset() }
        PomodoroAlarm.refresh(context)
    }

    fun skip() {
        timer.update { it.skip() }
        PomodoroAlarm.refresh(context)
    }

    fun setLabel(label: String) = timer.update { it.copy(label = label.take(60)) }

    fun setConfig(config: PomodoroConfig) = timer.update { if (it.idle) it.copy(config = config) else it }
}
