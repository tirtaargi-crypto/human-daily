package com.huly.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val title: String,
    val note: String,
    val date: Long?,
    val time: Int?,
    val priority: String,
    val repeat: String,
    val remind: Int?,
    /** Local date and time of the last edit, ISO text. */
    val updatedAt: String,
)

@Serializable
@Entity(tableName = "subtasks")
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val taskId: Long,
    val title: String,
    val done: Boolean,
)

@Serializable
@Entity(tableName = "task_done", primaryKeys = ["taskId", "date"])
data class TaskDoneEntity(val taskId: Long, val date: Long)

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY id")
    fun tasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM subtasks ORDER BY id")
    fun subtasks(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM task_done")
    fun done(): Flow<List<TaskDoneEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun task(id: Long): TaskEntity?

    @Insert
    suspend fun insert(entity: TaskEntity): Long

    @Update
    suspend fun update(entity: TaskEntity)

    @Insert
    suspend fun insertSubtasks(rows: List<SubtaskEntity>)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun clearSubtasks(taskId: Long)

    @Query("UPDATE subtasks SET done = :done WHERE id = :id")
    suspend fun setSubtask(id: Long, done: Boolean)

    @Query("UPDATE subtasks SET done = 0 WHERE taskId = :taskId")
    suspend fun resetSubtasks(taskId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addDone(row: TaskDoneEntity)

    @Query("DELETE FROM task_done WHERE taskId = :taskId AND date = :date")
    suspend fun removeDone(taskId: Long, date: Long)

    @Query("DELETE FROM task_done WHERE taskId = :taskId")
    suspend fun clearDone(taskId: Long)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Transaction
    suspend fun save(task: TaskEntity, subtasks: List<SubtaskEntity>) {
        val id = if (task.id == 0L) insert(task) else task.id.also { update(task) }
        clearSubtasks(id)
        insertSubtasks(subtasks.map { it.copy(id = 0, taskId = id) })
    }

    @Transaction
    suspend fun delete(id: Long) {
        clearSubtasks(id)
        clearDone(id)
        deleteTask(id)
    }
}

/** Phase 5 tables. */
internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `note` TEXT NOT NULL, `date` INTEGER, `time` INTEGER, " +
                "`priority` TEXT NOT NULL, `repeat` TEXT NOT NULL, `remind` INTEGER, `updatedAt` TEXT NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `subtasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`taskId` INTEGER NOT NULL, `title` TEXT NOT NULL, `done` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `task_done` (`taskId` INTEGER NOT NULL, `date` INTEGER NOT NULL, " +
                "PRIMARY KEY(`taskId`, `date`))",
        )
    }
}
