package com.huly.data

import com.huly.core.MAX_AMOUNT
import com.huly.core.Transaction
import com.huly.core.TxType
import com.huly.domain.Budget
import com.huly.domain.FinanceRepository
import com.huly.domain.SavingsGoal
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.map

@Singleton
class FinanceRepositoryImpl @Inject constructor(private val dao: FinanceDao) : FinanceRepository {
    override val transactions = dao.transactions().map { list -> list.map { it.toModel() } }
    override val budgets = dao.budgets().map { list -> list.map { Budget(it.category, it.amount) } }
    override val goals = dao.goals().map { list -> list.map { SavingsGoal(it.id, it.name, it.target, it.saved) } }

    override suspend fun transaction(id: Long): Transaction? = dao.transaction(id)?.toModel()

    override suspend fun save(transaction: Transaction) {
        require(transaction.amount in 1..MAX_AMOUNT) { "Invalid amount" }
        require(transaction.category.isNotBlank()) { "Category required" }
        val entity = TransactionEntity(
            transaction.id, transaction.type.name, transaction.amount, transaction.category.trim(),
            transaction.date.toEpochDay(), transaction.note.trim(),
        )
        if (transaction.id == 0L) dao.insert(entity) else dao.update(entity)
    }

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun setBudget(category: String, limit: Long) {
        require(limit in 1..MAX_AMOUNT) { "Invalid limit" }
        dao.saveBudget(BudgetEntity(category, limit))
    }

    override suspend fun removeBudget(category: String) = dao.removeBudget(category)

    override suspend fun addGoal(name: String, target: Long) {
        require(name.isNotBlank() && target in 1..MAX_AMOUNT) { "Invalid goal" }
        dao.insertGoal(GoalEntity(0, name.trim(), target, System.currentTimeMillis()))
    }

    override suspend fun deposit(goalId: Long, amount: Long): Boolean =
        dao.depositChecked(DepositEntity(0, goalId, amount, System.currentTimeMillis()))

    override suspend fun deleteGoal(id: Long) = dao.deleteGoal(id)

    private fun TransactionEntity.toModel() = Transaction(
        id, if (type == TxType.INCOME.name) TxType.INCOME else TxType.EXPENSE, amount, category,
        LocalDate.ofEpochDay(date), note,
    )
}
