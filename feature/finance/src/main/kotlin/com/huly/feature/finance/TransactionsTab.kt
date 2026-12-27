package com.huly.feature.finance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huly.core.Transaction
import com.huly.core.TxType
import com.huly.core.formatRupiah
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyDropdown
import com.huly.designsystem.HulySearchField
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.IndonesianLocale
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val dayFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", IndonesianLocale)

@Composable
internal fun TransactionsTab(state: FinanceState, month: YearMonth, onMonth: (Long) -> Unit, onEdit: (Long) -> Unit) {
    var direction by rememberSaveable { mutableIntStateOf(0) }
    var category by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    val c = Huly.colors

    val type = when (direction) {
        1 -> TxType.INCOME
        2 -> TxType.EXPENSE
        else -> null
    }
    // A search looks through every month, otherwise the list follows the selected month.
    val scoped = state.transactions.filter {
        (type == null || it.type == type) &&
            if (query.isBlank()) {
                YearMonth.from(it.date) == month
            } else {
                it.note.contains(query.trim(), ignoreCase = true) || it.category.contains(query.trim(), ignoreCase = true)
            }
    }
    val categories = listOf("Semua kategori") + scoped.map { it.category }.distinct().sorted()
    val selected = categories.indexOf(category).coerceAtLeast(0)
    val shown = if (selected == 0) scoped else scoped.filter { it.category == category }
    val days = shown.groupBy { it.date }.toList()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)) {
        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HulySearchField(query, { query = it }, Modifier.fillMaxWidth())
                if (query.isBlank()) {
                    PeriodSwitcher(monthName(month), onPrevious = { onMonth(-1) }, onNext = { onMonth(1) })
                } else {
                    Text("Hasil dari semua bulan", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
                HulyTabs(listOf("Semua", "Masuk", "Keluar"), direction, { direction = it })
                if (categories.size > 2) {
                    HulyDropdown(categories, selected, { category = if (it == 0) "" else categories[it] })
                }
            }
        }
        if (days.isEmpty()) item(key = "empty") { EmptyState("Tidak ada transaksi") }
        days.forEach { (date, list) ->
            item(key = "d$date") {
                val net = list.sumOf { if (it.type == TxType.INCOME) it.amount else -it.amount }
                Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp)) {
                    Text(
                        date.format(dayFormat), Modifier.weight(1f),
                        color = c.textSecondary, style = MaterialTheme.typography.titleSmall,
                    )
                    Text(formatRupiah(net), color = c.textSecondary, style = MaterialTheme.typography.titleSmall)
                }
            }
            items(list, key = { it.id }) { TransactionRow(it) { onEdit(it.id) } }
        }
    }
}

@Composable
private fun TransactionRow(item: Transaction, onClick: () -> Unit) {
    val c = Huly.colors
    val income = item.type == TxType.INCOME
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Ubah", onClick = onClick)) {
        Row(
            Modifier.heightIn(min = 60.dp).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(item.category, color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
                if (item.note.isNotBlank()) {
                    Text(
                        item.note, color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                (if (income) "+" else "-") + formatRupiah(item.amount),
                color = if (income) c.success else c.textPrimary,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        HorizontalDivider(color = c.border)
    }
}
