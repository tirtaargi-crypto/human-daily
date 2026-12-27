package com.huly.feature.finance

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.core.Transaction
import com.huly.core.TxType
import com.huly.core.budgetAlert
import com.huly.core.parseAmount
import com.huly.core.summarize
import com.huly.domain.Budget
import com.huly.domain.DefaultCategories
import com.huly.domain.FinanceRepository
import com.huly.domain.SavingsGoal
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FinanceState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
)

/** Defaults first, then whatever the user has typed before. */
internal fun categoriesFor(type: TxType, transactions: List<Transaction>): List<String> =
    (DefaultCategories.of(type) + transactions.filter { it.type == type }.map { it.category }).distinct()

@HiltViewModel
class FinanceViewModel @Inject constructor(private val repository: FinanceRepository) : ViewModel() {
    val state: StateFlow<FinanceState> =
        combine(repository.transactions, repository.budgets, repository.goals) { transactions, budgets, goals ->
            FinanceState(loading = false, transactions = transactions, budgets = budgets, goals = goals)
        }
            .catch { emit(FinanceState(loading = false, failed = true)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FinanceState())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            _message.value = null
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Gagal menyimpan"
            }
        }
    }

    fun setBudget(category: String, limit: Long) = write { repository.setBudget(category, limit) }
    fun removeBudget(category: String) = write { repository.removeBudget(category) }
    fun addGoal(name: String, target: Long) = write { repository.addGoal(name, target) }
    fun deleteGoal(id: Long) = write { repository.deleteGoal(id) }

    fun deposit(goalId: Long, amount: Long) = write {
        if (!repository.deposit(goalId, amount)) _message.value = "Saldo tabungan tidak cukup"
    }
}

data class TransactionForm(
    val type: TxType = TxType.EXPENSE,
    val amount: String = "",
    val category: String = "",
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    val error: String? = null,
    val busy: Boolean = false,
    val done: Boolean = false,
)

@HiltViewModel
class TransactionViewModel @Inject constructor(
    saved: SavedStateHandle,
    private val repository: FinanceRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val id: Long = saved.get<Long>("id") ?: 0L
    val editing = id != 0L

    private val _form = MutableStateFlow(TransactionForm(busy = id != 0L))
    val form = _form.asStateFlow()

    val transactions: StateFlow<List<Transaction>> =
        repository.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        if (editing) {
            viewModelScope.launch {
                val existing = repository.transaction(id)
                _form.value = if (existing == null) {
                    TransactionForm(done = true)
                } else {
                    TransactionForm(
                        existing.type, existing.amount.toString(), existing.category, existing.date, existing.note,
                    )
                }
            }
        }
    }

    fun change(transform: (TransactionForm) -> TransactionForm) = _form.update { transform(it).copy(error = null) }

    fun save() {
        val form = _form.value
        if (form.busy || form.done) return
        val amount = parseAmount(form.amount)
        val error = when {
            amount == null -> "Isi jumlah"
            form.category.isBlank() -> "Pilih kategori"
            else -> null
        }
        if (amount == null || error != null) {
            _form.value = form.copy(error = error)
            return
        }
        _form.value = form.copy(busy = true)
        val next = Transaction(id, form.type, amount, form.category.trim(), form.date, form.note.trim())
        viewModelScope.launch {
            try {
                val before = repository.transactions.first()
                repository.save(next)
                remind(before, next)
                _form.update { it.copy(done = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _form.update { it.copy(busy = false, error = "Gagal menyimpan") }
            }
        }
    }

    fun delete() {
        if (!editing) return
        _form.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                repository.delete(id)
                _form.update { it.copy(done = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _form.update { it.copy(busy = false, error = "Gagal menghapus") }
            }
        }
    }

    /** Announces a budget only when this record pushes the current month over a threshold. */
    private suspend fun remind(before: List<Transaction>, next: Transaction) {
        val month = YearMonth.now()
        if (next.type != TxType.EXPENSE || YearMonth.from(next.date) != month) return
        val limit = repository.budgets.first().firstOrNull { it.category == next.category }?.limit ?: return
        fun spent(list: List<Transaction>) =
            summarize(list, month).expenseByCategory.firstOrNull { it.category == next.category }?.amount ?: 0L
        val old = spent(before)
        val new = spent(before.filter { next.id == 0L || it.id != next.id } + next)
        val level = budgetAlert(old, new, limit) ?: return
        BudgetNotifier.notify(context, next.category, level, new, limit)
    }
}
