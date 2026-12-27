package com.huly.domain

import com.huly.core.Transaction
import com.huly.core.TxType
import kotlinx.coroutines.flow.Flow

/** Applies every month until removed. */
data class Budget(val category: String, val limit: Long)

data class SavingsGoal(val id: Long, val name: String, val target: Long, val saved: Long)

object DefaultCategories {
    private val expense = listOf(
        "Makan & minum", "Transportasi", "Belanja", "Tagihan", "Kesehatan",
        "Pendidikan", "Hiburan", "Sedekah", "Lainnya",
    )
    private val income = listOf("Gaji", "Usaha", "Hadiah", "Lainnya")

    fun of(type: TxType): List<String> = if (type == TxType.EXPENSE) expense else income
}

interface FinanceRepository {
    val transactions: Flow<List<Transaction>>
    val budgets: Flow<List<Budget>>
    val goals: Flow<List<SavingsGoal>>

    suspend fun transaction(id: Long): Transaction?

    /** Inserts when the id is 0, updates otherwise. */
    suspend fun save(transaction: Transaction)
    suspend fun delete(id: Long)
    suspend fun setBudget(category: String, limit: Long)
    suspend fun removeBudget(category: String)
    suspend fun addGoal(name: String, target: Long)

    /** A negative [amount] withdraws. False when that would take out more than is saved. */
    suspend fun deposit(goalId: Long, amount: Long): Boolean
    suspend fun deleteGoal(id: Long)
}
