package com.huly.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.serialization.Serializable

/** Every user-owned table. Downloaded Quran text and audio are not part of it. */
@Serializable
data class Tables(
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val reading: List<ReadingEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val deposits: List<DepositEntity> = emptyList(),
    val workouts: List<WorkoutEntity> = emptyList(),
    val water: List<WaterEntity> = emptyList(),
    val sleep: List<SleepEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val subtasks: List<SubtaskEntity> = emptyList(),
    val taskDone: List<TaskDoneEntity> = emptyList(),
)

@Dao
interface BackupDao {
    @Query("SELECT * FROM bookmarks") suspend fun bookmarks(): List<BookmarkEntity>
    @Query("SELECT * FROM reading") suspend fun reading(): List<ReadingEntity>
    @Query("SELECT * FROM transactions") suspend fun transactions(): List<TransactionEntity>
    @Query("SELECT * FROM budgets") suspend fun budgets(): List<BudgetEntity>
    @Query("SELECT * FROM goals") suspend fun goals(): List<GoalEntity>
    @Query("SELECT * FROM deposits") suspend fun deposits(): List<DepositEntity>
    @Query("SELECT * FROM workouts") suspend fun workouts(): List<WorkoutEntity>
    @Query("SELECT * FROM water") suspend fun water(): List<WaterEntity>
    @Query("SELECT * FROM sleep") suspend fun sleep(): List<SleepEntity>
    @Query("SELECT * FROM tasks") suspend fun tasks(): List<TaskEntity>
    @Query("SELECT * FROM subtasks") suspend fun subtasks(): List<SubtaskEntity>
    @Query("SELECT * FROM task_done") suspend fun taskDone(): List<TaskDoneEntity>

    @Query("DELETE FROM bookmarks") suspend fun clearBookmarks()
    @Query("DELETE FROM reading") suspend fun clearReading()
    @Query("DELETE FROM transactions") suspend fun clearTransactions()
    @Query("DELETE FROM budgets") suspend fun clearBudgets()
    @Query("DELETE FROM goals") suspend fun clearGoals()
    @Query("DELETE FROM deposits") suspend fun clearDeposits()
    @Query("DELETE FROM workouts") suspend fun clearWorkouts()
    @Query("DELETE FROM water") suspend fun clearWater()
    @Query("DELETE FROM sleep") suspend fun clearSleep()
    @Query("DELETE FROM tasks") suspend fun clearTasks()
    @Query("DELETE FROM subtasks") suspend fun clearSubtasks()
    @Query("DELETE FROM task_done") suspend fun clearTaskDone()

    @Insert suspend fun insertBookmarks(rows: List<BookmarkEntity>)
    @Insert suspend fun insertReading(rows: List<ReadingEntity>)
    @Insert suspend fun insertTransactions(rows: List<TransactionEntity>)
    @Insert suspend fun insertBudgets(rows: List<BudgetEntity>)
    @Insert suspend fun insertGoals(rows: List<GoalEntity>)
    @Insert suspend fun insertDeposits(rows: List<DepositEntity>)
    @Insert suspend fun insertWorkouts(rows: List<WorkoutEntity>)
    @Insert suspend fun insertWater(rows: List<WaterEntity>)
    @Insert suspend fun insertSleep(rows: List<SleepEntity>)
    @Insert suspend fun insertTasks(rows: List<TaskEntity>)
    @Insert suspend fun insertSubtasks(rows: List<SubtaskEntity>)
    @Insert suspend fun insertTaskDone(rows: List<TaskDoneEntity>)

    @Transaction
    suspend fun read(): Tables = Tables(
        bookmarks(), reading(), transactions(), budgets(), goals(), deposits(), workouts(), water(), sleep(),
        tasks(), subtasks(), taskDone(),
    )

    /** All or nothing: a bad backup leaves the data on the phone untouched. */
    @Transaction
    suspend fun replace(tables: Tables, withTasks: Boolean) {
        clearBookmarks()
        clearReading()
        clearTransactions()
        clearBudgets()
        clearGoals()
        clearDeposits()
        clearWorkouts()
        clearWater()
        clearSleep()
        insertBookmarks(tables.bookmarks)
        insertReading(tables.reading)
        insertTransactions(tables.transactions)
        insertBudgets(tables.budgets)
        insertGoals(tables.goals)
        insertDeposits(tables.deposits)
        insertWorkouts(tables.workouts)
        insertWater(tables.water)
        insertSleep(tables.sleep)
        // A backup made before tasks existed must not wipe the ones on the phone.
        if (!withTasks) return
        clearTasks()
        clearSubtasks()
        clearTaskDone()
        insertTasks(tables.tasks)
        insertSubtasks(tables.subtasks)
        insertTaskDone(tables.taskDone)
    }
}
