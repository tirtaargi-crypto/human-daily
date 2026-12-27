package com.huly.core

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceTest {
    private fun tx(type: TxType, amount: Long, category: String, date: String) =
        Transaction(0, type, amount, category, LocalDate.parse(date), "")

    private val data = listOf(
        tx(TxType.INCOME, 5_000_000, "Gaji", "2026-12-01"),
        tx(TxType.EXPENSE, 25_000, "Makan & minum", "2026-12-01"),
        tx(TxType.EXPENSE, 200_000, "Transportasi", "2026-12-31"),
        tx(TxType.EXPENSE, 75_000, "Makan & minum", "2026-12-15"),
        tx(TxType.EXPENSE, 999, "Lainnya", "2026-11-30"),
    )

    @Test
    fun formatsRupiah() {
        assertEquals("Rp0", formatRupiah(0))
        assertEquals("Rp1.250.000", formatRupiah(1_250_000))
        assertEquals("-Rp500", formatRupiah(-500))
        assertEquals("850 rb", compactRupiah(850_000))
        assertEquals("1,2 jt", compactRupiah(1_250_000))
        assertEquals("3 M", compactRupiah(3_000_000_000))
    }

    @Test
    fun parsesAmounts() {
        assertEquals(25_000L, parseAmount("Rp 25.000"))
        assertNull(parseAmount(""))
        assertNull(parseAmount("000"))
        assertEquals(MAX_AMOUNT, parseAmount("9999999999999999999999"))
    }

    @Test
    fun summarizesOneMonth() {
        val summary = summarize(data, YearMonth.of(2026, 12))
        assertEquals(5_000_000L, summary.income)
        assertEquals(300_000L, summary.expense)
        assertEquals(4_700_000L, summary.balance)
        assertEquals(
            listOf(CategoryTotal("Transportasi", 200_000), CategoryTotal("Makan & minum", 100_000)),
            summary.expenseByCategory,
        )
    }

    @Test
    fun buildsMonthlyTrend() {
        val totals = monthlyTotals(data, YearMonth.of(2026, 12), 3)
        assertEquals(listOf(10, 11, 12), totals.map { it.month.monthValue })
        assertEquals(listOf(0L, 999L, 300_000L), totals.map { it.expense })
        assertNull(percentChange(10, 0))
        assertEquals(-50, percentChange(50, 100))
    }

    @Test
    fun alertsOnlyWhenALevelIsCrossed() {
        assertNull(budgetAlert(0, 79, 100))
        assertEquals(BudgetLevel.NEAR, budgetAlert(0, 80, 100))
        assertNull(budgetAlert(80, 100, 100))
        assertEquals(BudgetLevel.OVER, budgetAlert(90, 101, 100))
        assertNull(budgetAlert(120, 130, 100))
    }
}
