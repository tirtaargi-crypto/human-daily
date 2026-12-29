package com.huly.feature.productivity

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.core.Task
import com.huly.domain.TaskRepository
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TasksState(val loading: Boolean = true, val failed: Boolean = false, val tasks: List<Task> = emptyList())

@HiltViewModel
class ProductivityViewModel @Inject constructor(
    private val repository: TaskRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    val state: StateFlow<TasksState> = repository.tasks
        .map { TasksState(loading = false, tasks = it) }
        .catch { emit(TasksState(loading = false, failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TasksState())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            _message.value = null
            try {
                block()
                ReminderScheduler.refresh(context)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Gagal menyimpan"
            }
        }
    }

    fun setDone(id: Long, day: LocalDate, done: Boolean) = write { repository.setDone(id, day, done) }
    fun setSubtask(id: Long, done: Boolean) = write { repository.setSubtask(id, done) }
}

data class EditState(
    /** Null while an existing task is loading. */
    val task: Task? = null,
    val busy: Boolean = false,
    val closed: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class TaskEditViewModel @Inject constructor(
    private val repository: TaskRepository,
    @ApplicationContext private val context: Context,
    saved: SavedStateHandle,
) : ViewModel() {
    private val id: Long = saved["id"] ?: 0L
    private val _state = MutableStateFlow(EditState())
    val state = _state.asStateFlow()

    init {
        val day: Long = saved["day"] ?: -1L
        if (id == 0L) {
            _state.value = EditState(Task(0, "", date = if (day >= 0) LocalDate.ofEpochDay(day) else null))
        } else {
            viewModelScope.launch {
                val task = runCatching { repository.tasks.first().firstOrNull { it.id == id } }.getOrNull()
                _state.value = if (task == null) EditState(closed = true) else EditState(task)
            }
        }
    }

    fun change(transform: (Task) -> Task) {
        _state.update { it.copy(task = it.task?.let(transform), error = null) }
    }

    private fun finish(block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                block()
                ReminderScheduler.refresh(context)
                _state.update { it.copy(closed = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = "Gagal menyimpan. Coba lagi.") }
            }
        }
    }

    fun save() {
        val task = _state.value.task ?: return
        if (task.title.isNotBlank()) finish { repository.save(task) }
    }

    fun delete() = finish { repository.delete(id) }
}
