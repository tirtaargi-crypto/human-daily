package com.huly.data

import com.huly.core.Priority
import com.huly.core.Repeat
import com.huly.core.Subtask
import com.huly.core.Task
import com.huly.domain.TaskRepository
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

@Singleton
class TaskRepositoryImpl @Inject constructor(private val dao: TaskDao) : TaskRepository {
    override val tasks: Flow<List<Task>> = combine(dao.tasks(), dao.subtasks(), dao.done()) { tasks, subtasks, done ->
        val parts = subtasks.groupBy { it.taskId }
        val ticks = done.groupBy { it.taskId }
        tasks.map { row ->
            Task(
                id = row.id,
                title = row.title,
                note = row.note,
                date = row.date?.let(LocalDate::ofEpochDay),
                time = row.time,
                priority = Priority.entries.firstOrNull { it.name == row.priority } ?: Priority.NORMAL,
                repeat = Repeat.entries.firstOrNull { it.name == row.repeat } ?: Repeat.NONE,
                remind = row.remind,
                doneDates = ticks[row.id].orEmpty().map { LocalDate.ofEpochDay(it.date) }.toSet(),
                subtasks = parts[row.id].orEmpty().map { Subtask(it.id, it.title, it.done) },
                updatedAt = runCatching { LocalDateTime.parse(row.updatedAt) }.getOrDefault(LocalDateTime.MIN),
            )
        }
    }

    override suspend fun save(task: Task) = dao.save(
        TaskEntity(
            task.id, task.title.trim(), task.note.trim(), task.date?.toEpochDay(), task.time,
            task.priority.name,
            // Without a date there is nothing to repeat from or remind about.
            if (task.date == null) Repeat.NONE.name else task.repeat.name,
            task.remind?.takeIf { task.date != null },
            LocalDateTime.now().toString(),
        ),
        task.subtasks.map { SubtaskEntity(0, task.id, it.title.trim(), it.done) },
    )

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun setDone(id: Long, day: LocalDate, done: Boolean) {
        val task = dao.task(id) ?: return
        val once = task.repeat == Repeat.NONE.name
        if (done) {
            dao.addDone(TaskDoneEntity(id, day.toEpochDay()))
            if (!once) dao.resetSubtasks(id)
        } else if (once) {
            dao.clearDone(id)
        } else {
            dao.removeDone(id, day.toEpochDay())
        }
    }

    override suspend fun setSubtask(id: Long, done: Boolean) = dao.setSubtask(id, done)
}
