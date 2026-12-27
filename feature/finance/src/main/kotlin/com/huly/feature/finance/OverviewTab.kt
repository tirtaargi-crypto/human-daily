package com.huly.feature.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.huly.core.BudgetLevel
import com.huly.core.CategoryTotal
import com.huly.core.budgetLevel
import com.huly.core.compactRupiah
import com.huly.core.formatRupiah
import com.huly.core.monthlyTotals
import com.huly.core.percentChange
import com.huly.core.summarize
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.HulySurface
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.PairedBarChart
import com.huly.designsystem.SectionHeader
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import kotlin.math.abs

@Composable
internal fun OverviewTab(state: FinanceState, month: YearMonth, onMonth: (Long) -> Unit) {
    var yearly by rememberSaveable { mutableIntStateOf(0) }
    val c = Huly.colors
    val isYear = yearly == 1
    val summary = if (isYear) {
        summarize(state.transactions, LocalDate.of(month.year, 1, 1), LocalDate.of(month.year, 12, 31))
    } else {
        summarize(state.transactions, month)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HulyTabs(listOf("Bulan", "Tahun"), yearly, { yearly = it })
        val step = if (isYear) 12L else 1L
        PeriodSwitcher(
            if (isYear) "${month.year}" else monthName(month),
            onPrevious = { onMonth(-step) },
            onNext = { onMonth(step) },
        )

        HulySurface(Modifier.fillMaxWidth(), color = c.accentSoft) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text("Selisih", color = c.textSecondary, style = MaterialTheme.typography.labelMedium)
                    Text(formatRupiah(summary.balance), color = c.textPrimary, style = MaterialTheme.typography.displaySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Figure("Pemasukan", summary.income, Modifier.weight(1f))
                    Figure("Pengeluaran", summary.expense, Modifier.weight(1f))
                }
            }
        }

        if (!isYear) {
            val previous = summarize(state.transactions, month.minusMonths(1))
            percentChange(summary.expense, previous.expense)?.let { change ->
                val text = when {
                    change > 0 -> "Pengeluaran naik $change% dari bulan sebelumnya"
                    change < 0 -> "Pengeluaran turun ${abs(change)}% dari bulan sebelumnya"
                    else -> "Pengeluaran sama dengan bulan sebelumnya"
                }
                Text(text, color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
            }
            state.budgets.forEach { budget ->
                val spent = summary.expenseByCategory.firstOrNull { it.category == budget.category }?.amount ?: 0L
                val level = budgetLevel(spent, budget.limit)
                if (level != BudgetLevel.OK) {
                    val over = level == BudgetLevel.OVER
                    Text(
                        "${budget.category} ${if (over) "melewati" else "mendekati"} anggaran: " +
                            "${formatRupiah(spent)} dari ${formatRupiah(budget.limit)}",
                        color = if (over) c.error else c.warning,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        if (summary.income == 0L && summary.expense == 0L) {
            EmptyState("Belum ada transaksi", hint = "Catat pemasukan atau pengeluaran")
        }
        Breakdown("Pengeluaran per kategori", summary.expenseByCategory, summary.expense, c.accent)
        Breakdown("Pemasukan per kategori", summary.incomeByCategory, summary.income, c.gold)

        val count = if (isYear) 12 else 6
        val trend = monthlyTotals(state.transactions, if (isYear) YearMonth.of(month.year, 12) else month, count)
        if (trend.any { it.income > 0 || it.expense > 0 }) {
            SectionHeader(if (isYear) "Per bulan" else "6 bulan terakhir")
            val bars = trend.map {
                val style = if (isYear) TextStyle.NARROW else TextStyle.SHORT
                Triple(it.month.month.getDisplayName(style, IndonesianLocale), it.income, it.expense)
            }
            val description = trend.joinToString("; ") {
                "${monthName(it.month)}: masuk ${formatRupiah(it.income)}, keluar ${formatRupiah(it.expense)}"
            }
            PairedBarChart(bars, description)
            val highest = trend.maxOf { maxOf(it.income, it.expense) }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Legend("Masuk", c.accent)
                Legend("Keluar", c.gold)
                Text(
                    "Tertinggi Rp${compactRupiah(highest)}",
                    color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun Figure(label: String, amount: Long, modifier: Modifier) {
    val c = Huly.colors
    Column(modifier) {
        Text(label, color = c.textSecondary, style = MaterialTheme.typography.labelMedium)
        Text(formatRupiah(amount), color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Breakdown(title: String, totals: List<CategoryTotal>, total: Long, color: Color) {
    if (totals.isEmpty()) return
    val c = Huly.colors
    SectionHeader(title)
    totals.forEach {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(it.category, Modifier.weight(1f), color = c.textPrimary, style = MaterialTheme.typography.bodyLarge)
                Text(formatRupiah(it.amount), color = c.textPrimary, style = MaterialTheme.typography.titleSmall)
            }
            val share = it.amount.toFloat() / total.coerceAtLeast(1L)
            HulyProgress(share, "${it.category} ${(share * 100).toInt()} persen", color = color)
        }
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(label, color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}
