package com.huly.core

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TxType { INCOME, EXPENSE }

/** [amount] is in whole rupiah and always positive; [type] gives the direction. */
data class Transaction(
    val id: Long,
    val type: TxType,
    val amount: Long,
    val category: String,
    val date: LocalDate,
    val note: String,
)

/** Largest amount accepted per record. Keeps every total far from Long overflow. */
const val MAX_AMOUNT = 999_999_999_999L

private fun grouped(value: Long): String =
    abs(value).toString().reversed().chunked(3).joinToString(".").reversed()

fun formatRupiah(amount: Long): String = (if (amount < 0) "-Rp" else "Rp") + grouped(amount)

/** Short form for chart labels: 850 rb, 1,2 jt, 3 M. */
fun compactRupiah(amount: Long): String {
    fun scaled(unit: Long, suffix: String): String {
        val tenths = abs(amount) * 10 / unit
        val text = if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10},${tenths % 10}"
        return (if (amount < 0) "-" else "") + "$text $suffix"
    }
    return when {
        abs(amount) >= 1_000_000_000 -> scaled(1_000_000_000, "M")
        abs(amount) >= 1_000_000 -> scaled(1_000_000, "jt")
        abs(amount) >= 1_000 -> scaled(1_000, "rb")
        else -> "$amount"
    }
}

/** Keeps digits only, so pasted text such as "Rp 25.000" works. Null when empty or zero. */
fun parseAmount(text: String): Long? =
    text.filter { it in '0'..'9' }.trimStart('0').take(MAX_AMOUNT.toString().length).toLongOrNull()

data class CategoryTotal(val category: String, val amount: Long)

data class PeriodSummary(
    val income: Long,
    val expense: Long,
    val expenseByCategory: List<CategoryTotal>,
    val incomeByCategory: List<CategoryTotal>,
) {
    val balance: Long get() = income - expense
}

private fun byCategory(items: List<Transaction>): List<CategoryTotal> =
    items.groupBy { it.category }
        .map { (category, list) -> CategoryTotal(category, list.sumOf { it.amount }) }
        .sortedByDescending { it.amount }

/** Both ends inclusive. */
fun summarize(transactions: List<Transaction>, from: LocalDate, to: LocalDate): PeriodSummary {
    val inside = transactions.filter { it.date >= from && it.date <= to }
    val (income, expense) = inside.partition { it.type == TxType.INCOME }
    return PeriodSummary(
        income.sumOf { it.amount }, expense.sumOf { it.amount }, byCategory(expense), byCategory(income),
    )
}

fun summarize(transactions: List<Transaction>, month: YearMonth): PeriodSummary =
    summarize(transactions, month.atDay(1), month.atEndOfMonth())

data class MonthTotal(val month: YearMonth, val income: Long, val expense: Long)

/** [count] months ending with [end], oldest first. */
fun monthlyTotals(transactions: List<Transaction>, end: YearMonth, count: Int): List<MonthTotal> {
    val grouped = transactions.groupBy { YearMonth.from(it.date) }
    return (count - 1 downTo 0).map { back ->
        val month = end.minusMonths(back.toLong())
        val (income, expense) = grouped[month].orEmpty().partition { it.type == TxType.INCOME }
        MonthTotal(month, income.sumOf { it.amount }, expense.sumOf { it.amount })
    }
}

/** Change from [previous] to [current] in percent. Null when there is nothing to compare with. */
fun percentChange(current: Long, previous: Long): Int? =
    if (previous == 0L) null else ((current - previous) * 100.0 / previous).roundToInt()

enum class BudgetLevel { OK, NEAR, OVER }

/** NEAR from 80 percent of the limit, OVER once the limit is passed. */
fun budgetLevel(spent: Long, limit: Long): BudgetLevel = when {
    spent > limit -> BudgetLevel.OVER
    spent * 5 >= limit * 4 -> BudgetLevel.NEAR
    else -> BudgetLevel.OK
}

/** The level worth announcing when spending moves from [before] to [after], or null. */
fun budgetAlert(before: Long, after: Long, limit: Long): BudgetLevel? {
    val next = budgetLevel(after, limit)
    return next.takeIf { it > budgetLevel(before, limit) }
}
