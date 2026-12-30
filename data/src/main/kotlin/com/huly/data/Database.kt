package com.huly.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "bookmarks", primaryKeys = ["surah", "ayah"])
data class BookmarkEntity(val surah: Int, val ayah: Int, val surahName: String, val createdAt: Long)

@Serializable
@Entity(tableName = "reading")
data class ReadingEntity(@PrimaryKey val surah: Int, val ayah: Int, val surahName: String, val updatedAt: Long)

@Dao
interface QuranDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun bookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT COUNT(*) FROM bookmarks WHERE surah = :surah AND ayah = :ayah")
    suspend fun countBookmark(surah: Int, ayah: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(entity: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE surah = :surah AND ayah = :ayah")
    suspend fun removeBookmark(surah: Int, ayah: Int)

    @Query("SELECT * FROM reading ORDER BY updatedAt DESC")
    fun reading(): Flow<List<ReadingEntity>>

    @Upsert
    suspend fun saveReading(entity: ReadingEntity)
}

@Database(
    entities = [
        BookmarkEntity::class, ReadingEntity::class,
        TransactionEntity::class, BudgetEntity::class, GoalEntity::class, DepositEntity::class,
        WorkoutEntity::class, WaterEntity::class, SleepEntity::class,
        TaskEntity::class, SubtaskEntity::class, TaskDoneEntity::class,
        NoteEntity::class, DeckEntity::class, CardEntity::class, FocusSessionEntity::class,
        HabitEntity::class, HabitCheckEntity::class, JournalEntity::class,
    ],
    version = 5,
)
abstract class HulyDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
    abstract fun financeDao(): FinanceDao
    abstract fun healthDao(): HealthDao
    abstract fun backupDao(): BackupDao
    abstract fun taskDao(): TaskDao
    abstract fun learningDao(): LearningDao
    abstract fun growthDao(): GrowthDao
}
