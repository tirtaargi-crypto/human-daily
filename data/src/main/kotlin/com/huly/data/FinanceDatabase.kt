package com.huly.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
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
@Entity(tableName = "transactions", indices = [Index("date")])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val type: String,
    val amount: Long,
    val category: String,
    /** Epoch day, so that the date never shifts with the time zone. */
    val date: Long,
    val note: String,
)

@Serializable
@Entity(tableName = "budgets")
data class BudgetEntity(@PrimaryKey val category: String, val amount: Long)

@Serializable
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val target: Long,
    val createdAt: Long,
)

@Serializable
@Entity(tableName = "deposits", indices = [Index("goalId")])
data class DepositEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val goalId: Long,
    val amount: Long,
    val createdAt: Long,
)

data class GoalWithSaved(val id: Long, val name: String, val target: Long, val saved: Long)

@Dao
interface FinanceDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun transactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun transaction(id: Long): TransactionEntity?

    @Insert
    suspend fun insert(entity: TransactionEntity)

    @Update
    suspend fun update(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM budgets ORDER BY category")
    fun budgets(): Flow<List<BudgetEntity>>

    @Upsert
    suspend fun saveBudget(entity: BudgetEntity)

    @Query("DELETE FROM budgets WHERE category = :category")
    suspend fun removeBudget(category: String)

    @Query(
        "SELECT g.id AS id, g.name AS name, g.target AS target, COALESCE(SUM(d.amount), 0) AS saved " +
            "FROM goals g LEFT JOIN deposits d ON d.goalId = g.id " +
            "GROUP BY g.id, g.name, g.target, g.createdAt ORDER BY g.createdAt",
    )
    fun goals(): Flow<List<GoalWithSaved>>

    @Insert
    suspend fun insertGoal(entity: GoalEntity)

    @Query("SELECT COUNT(*) FROM goals WHERE id = :id")
    suspend fun countGoal(id: Long): Int

    @Query("SELECT COALESCE(SUM(amount), 0) FROM deposits WHERE goalId = :goalId")
    suspend fun saved(goalId: Long): Long

    @Insert
    suspend fun insertDeposit(entity: DepositEntity)

    /** Checked and written in one transaction, so a balance can never go below zero. */
    @Transaction
    suspend fun depositChecked(entity: DepositEntity): Boolean {
        if (countGoal(entity.goalId) == 0 || saved(entity.goalId) + entity.amount < 0) return false
        insertDeposit(entity)
        return true
    }

    @Query("DELETE FROM deposits WHERE goalId = :goalId")
    suspend fun removeDeposits(goalId: Long)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun removeGoal(id: Long)

    @Transaction
    suspend fun deleteGoal(id: Long) {
        removeDeposits(id)
        removeGoal(id)
    }
}

/** Phase 3 tables. The SQL must stay identical to what Room expects for the entities above. */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`type` TEXT NOT NULL, `amount` INTEGER NOT NULL, `category` TEXT NOT NULL, " +
                "`date` INTEGER NOT NULL, `note` TEXT NOT NULL)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `budgets` (`category` TEXT NOT NULL, `amount` INTEGER NOT NULL, " +
                "PRIMARY KEY(`category`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `target` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `deposits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`goalId` INTEGER NOT NULL, `amount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_deposits_goalId` ON `deposits` (`goalId`)")
    }
}
