package com.huly.domain

import com.huly.core.Task
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    val tasks: Flow<List<Task>>

    /** Creates the task when its id is 0. The subtasks given replace the stored ones. */
    suspend fun save(task: Task)
    suspend fun delete(id: Long)

    /** Ticks or unticks a task on [day]. Finishing a repeat also clears its subtasks for next time. */
    suspend fun setDone(id: Long, day: LocalDate, done: Boolean)
    suspend fun setSubtask(id: Long, done: Boolean)
}
