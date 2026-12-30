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
    val notes: List<NoteEntity> = emptyList(),
    val decks: List<DeckEntity> = emptyList(),
    val cards: List<CardEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitChecks: List<HabitCheckEntity> = emptyList(),
    val journal: List<JournalEntity> = emptyList(),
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
    @Query("SELECT * FROM notes") suspend fun notes(): List<NoteEntity>
    @Query("SELECT * FROM decks") suspend fun decks(): List<DeckEntity>
    @Query("SELECT * FROM cards") suspend fun cards(): List<CardEntity>
    @Query("SELECT * FROM focus_sessions") suspend fun focusSessions(): List<FocusSessionEntity>
    @Query("SELECT * FROM habits") suspend fun habits(): List<HabitEntity>
    @Query("SELECT * FROM habit_checks") suspend fun habitChecks(): List<HabitCheckEntity>
    @Query("SELECT * FROM journal") suspend fun journal(): List<JournalEntity>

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
    @Query("DELETE FROM notes") suspend fun clearNotes()
    @Query("DELETE FROM decks") suspend fun clearDecks()
    @Query("DELETE FROM cards") suspend fun clearCards()
    @Query("DELETE FROM focus_sessions") suspend fun clearFocusSessions()
    @Query("DELETE FROM habits") suspend fun clearHabits()
    @Query("DELETE FROM habit_checks") suspend fun clearHabitChecks()
    @Query("DELETE FROM journal") suspend fun clearJournal()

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
    @Insert suspend fun insertNotes(rows: List<NoteEntity>)
    @Insert suspend fun insertDecks(rows: List<DeckEntity>)
    @Insert suspend fun insertCards(rows: List<CardEntity>)
    @Insert suspend fun insertFocusSessions(rows: List<FocusSessionEntity>)
    @Insert suspend fun insertHabits(rows: List<HabitEntity>)
    @Insert suspend fun insertHabitChecks(rows: List<HabitCheckEntity>)
    @Insert suspend fun insertJournal(rows: List<JournalEntity>)

    @Transaction
    suspend fun read(): Tables = Tables(
        bookmarks(), reading(), transactions(), budgets(), goals(), deposits(), workouts(), water(), sleep(),
        tasks(), subtasks(), taskDone(),
        notes(), decks(), cards(), focusSessions(), habits(), habitChecks(), journal(),
    )

    /**
     * All or nothing: a bad backup leaves the data on the phone untouched. A backup made before a
     * feature existed (see [SNAPSHOT_VERSION]) must not wipe what the phone has for that feature.
     */
    @Transaction
    suspend fun replace(tables: Tables, version: Int) {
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
        if (version >= 2) {
            clearTasks()
            clearSubtasks()
            clearTaskDone()
            insertTasks(tables.tasks)
            insertSubtasks(tables.subtasks)
            insertTaskDone(tables.taskDone)
        }
        if (version >= 3) {
            clearNotes()
            clearDecks()
            clearCards()
            clearFocusSessions()
            clearHabits()
            clearHabitChecks()
            clearJournal()
            insertNotes(tables.notes)
            insertDecks(tables.decks)
            insertCards(tables.cards)
            insertFocusSessions(tables.focusSessions)
            insertHabits(tables.habits)
            insertHabitChecks(tables.habitChecks)
            insertJournal(tables.journal)
        }
    }
}
