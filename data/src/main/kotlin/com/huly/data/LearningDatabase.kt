package com.huly.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val title: String,
    val body: String,
    val label: String,
    val pinned: Boolean,
    /** Epoch milliseconds. */
    val updatedAt: Long,
)

@Serializable
@Entity(tableName = "decks")
data class DeckEntity(@PrimaryKey(autoGenerate = true) val id: Long, val name: String)

@Serializable
@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val deckId: Long,
    val front: String,
    val back: String,
    val box: Int,
    /** Epoch day; 0 for a card never reviewed. */
    val due: Long,
)

@Serializable
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val date: Long,
    val minutes: Int,
    val label: String,
)

@Serializable
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    /** Weekday bit mask, Monday first. */
    val days: Int,
    val createdOn: Long,
)

@Serializable
@Entity(tableName = "habit_checks", primaryKeys = ["habitId", "date"])
data class HabitCheckEntity(val habitId: Long, val date: Long)

@Serializable
@Entity(tableName = "journal")
data class JournalEntity(
    @PrimaryKey val date: Long,
    /** 1 to 5, or 0 when not chosen. */
    val mood: Int,
    val story: String,
    val wentWell: String,
    val improve: String,
)

@Dao
interface LearningDao {
    @Query("SELECT * FROM notes")
    fun notes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun note(id: Long): NoteEntity?

    @Insert
    suspend fun insertNote(entity: NoteEntity): Long

    @Update
    suspend fun updateNote(entity: NoteEntity): Int

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("SELECT * FROM decks ORDER BY name COLLATE NOCASE")
    fun decks(): Flow<List<DeckEntity>>

    @Query("SELECT * FROM cards ORDER BY id")
    fun cards(): Flow<List<CardEntity>>

    @Upsert
    suspend fun saveDeck(entity: DeckEntity)

    @Upsert
    suspend fun saveCard(entity: CardEntity)

    @Query("UPDATE cards SET box = :box, due = :due WHERE id = :id")
    suspend fun schedule(id: Long, box: Int, due: Long)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteCard(id: Long)

    @Query("DELETE FROM cards WHERE deckId = :deckId")
    suspend fun deleteCards(deckId: Long)

    @Query("DELETE FROM decks WHERE id = :id")
    suspend fun deleteDeckRow(id: Long)

    @Transaction
    suspend fun deleteDeck(id: Long) {
        deleteCards(id)
        deleteDeckRow(id)
    }

    @Query("SELECT * FROM focus_sessions")
    fun sessions(): Flow<List<FocusSessionEntity>>

    @Insert
    suspend fun addSession(entity: FocusSessionEntity)
}

@Dao
interface GrowthDao {
    @Query("SELECT * FROM habits ORDER BY id")
    fun habits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_checks")
    fun checks(): Flow<List<HabitCheckEntity>>

    @Upsert
    suspend fun saveHabit(entity: HabitEntity)

    @Upsert
    suspend fun addCheck(entity: HabitCheckEntity)

    @Query("DELETE FROM habit_checks WHERE habitId = :habitId AND date = :date")
    suspend fun removeCheck(habitId: Long, date: Long)

    @Query("DELETE FROM habit_checks WHERE habitId = :habitId")
    suspend fun clearChecks(habitId: Long)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitRow(id: Long)

    @Transaction
    suspend fun deleteHabit(id: Long) {
        clearChecks(id)
        deleteHabitRow(id)
    }

    @Query("SELECT * FROM journal ORDER BY date DESC")
    fun journal(): Flow<List<JournalEntity>>

    @Upsert
    suspend fun saveEntry(entity: JournalEntity)

    @Query("DELETE FROM journal WHERE date = :date")
    suspend fun deleteEntry(date: Long)
}

/** Phase 6 tables. */
internal val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `body` TEXT NOT NULL, `label` TEXT NOT NULL, " +
                "`pinned` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `decks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cards` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`deckId` INTEGER NOT NULL, `front` TEXT NOT NULL, `back` TEXT NOT NULL, " +
                "`box` INTEGER NOT NULL, `due` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `focus_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`date` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `label` TEXT NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `days` INTEGER NOT NULL, `createdOn` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `habit_checks` (`habitId` INTEGER NOT NULL, `date` INTEGER NOT NULL, " +
                "PRIMARY KEY(`habitId`, `date`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `journal` (`date` INTEGER NOT NULL, `mood` INTEGER NOT NULL, " +
                "`story` TEXT NOT NULL, `wentWell` TEXT NOT NULL, `improve` TEXT NOT NULL, PRIMARY KEY(`date`))",
        )
    }
}
