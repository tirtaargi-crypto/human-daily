package com.huly.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val date: Long,
    val minutes: Int,
    val exercises: Int,
    val sets: Int,
    val effort: String,
)

@Serializable
@Entity(tableName = "water")
data class WaterEntity(@PrimaryKey val date: Long, val ml: Int)

@Serializable
@Entity(tableName = "sleep")
data class SleepEntity(@PrimaryKey val date: Long, val bed: Int, val wake: Int, val quality: Int)

@Dao
interface HealthDao {
    @Query("SELECT * FROM workouts ORDER BY date DESC, id DESC")
    fun workouts(): Flow<List<WorkoutEntity>>

    @Insert
    suspend fun insertWorkout(entity: WorkoutEntity)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    @Query("SELECT * FROM water ORDER BY date DESC")
    fun water(): Flow<List<WaterEntity>>

    @Query("SELECT COALESCE(SUM(ml), 0) FROM water WHERE date = :date")
    suspend fun waterOn(date: Long): Int

    @Upsert
    suspend fun saveWater(entity: WaterEntity)

    @Transaction
    suspend fun addWater(date: Long, delta: Int) {
        saveWater(WaterEntity(date, (waterOn(date) + delta).coerceIn(0, 10_000)))
    }

    @Query("SELECT * FROM sleep ORDER BY date DESC")
    fun sleep(): Flow<List<SleepEntity>>

    @Upsert
    suspend fun saveSleep(entity: SleepEntity)

    @Query("DELETE FROM sleep WHERE date = :date")
    suspend fun deleteSleep(date: Long)
}

/** Phase 4 tables. */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `workouts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`date` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `exercises` INTEGER NOT NULL, " +
                "`sets` INTEGER NOT NULL, `effort` TEXT NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `water` (`date` INTEGER NOT NULL, `ml` INTEGER NOT NULL, PRIMARY KEY(`date`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sleep` (`date` INTEGER NOT NULL, `bed` INTEGER NOT NULL, " +
                "`wake` INTEGER NOT NULL, `quality` INTEGER NOT NULL, PRIMARY KEY(`date`))",
        )
    }
}
