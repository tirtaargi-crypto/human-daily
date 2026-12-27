package com.huly.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.TxType
import com.huly.core.formatRupiah
import com.huly.core.parseAmount
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val DAY_MILLIS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TransactionViewModel = hiltViewModel(),
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    var custom by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val c = Huly.colors

    LaunchedEffect(form.done) { if (form.done) onBack() }

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(if (viewModel.editing) "Ubah transaksi" else "Transaksi baru", onBack = onBack)
        HulyTabs(listOf("Pengeluaran", "Pemasukan"), if (form.type == TxType.EXPENSE) 0 else 1, { index ->
            val type = if (index == 0) TxType.EXPENSE else TxType.INCOME
            if (type != form.type) {
                custom = false
                viewModel.change { it.copy(type = type, category = "") }
            }
        })

        Text(
            formatRupiah(parseAmount(form.amount) ?: 0L),
            color = c.textPrimary, style = MaterialTheme.typography.displaySmall,
        )
        HulyTextField(
            value = form.amount,
            onValueChange = { text -> viewModel.change { it.copy(amount = text.filter { ch -> ch in '0'..'9' }.take(12)) } },
            label = "Jumlah",
            modifier = Modifier.fillMaxWidth(),
            placeholder = "0",
            keyboardType = KeyboardType.Number,
        )

        SectionHeader("Kategori")
        val categories = categoriesFor(form.type, transactions)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { name ->
                FilterChip(
                    selected = !custom && form.category == name,
                    onClick = {
                        custom = false
                        viewModel.change { it.copy(category = name) }
                    },
                    label = { Text(name) },
                )
            }
            FilterChip(
                selected = custom,
                onClick = {
                    custom = true
                    viewModel.change { it.copy(category = "") }
                },
                label = { Text("Kategori baru") },
            )
        }
        if (custom) {
            HulyTextField(
                form.category, { text -> viewModel.change { it.copy(category = text.take(30)) } },
                "Nama kategori", Modifier.fillMaxWidth(),
            )
        }

        SectionHeader("Tanggal")
        val today = LocalDate.now()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(form.date == today, { viewModel.change { it.copy(date = today) } }, { Text("Hari ini") })
            FilterChip(
                form.date == today.minusDays(1),
                { viewModel.change { it.copy(date = today.minusDays(1)) } },
                { Text("Kemarin") },
            )
            val other = form.date != today && form.date != today.minusDays(1)
            FilterChip(
                other,
                { picking = true },
                {
                    Text(
                        if (other) {
                            form.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", IndonesianLocale))
                        } else {
                            "Pilih tanggal"
                        },
                    )
                },
            )
        }

        HulyTextField(
            form.note, { text -> viewModel.change { it.copy(note = text.take(120)) } },
            "Catatan (opsional)", Modifier.fillMaxWidth(),
        )

        form.error?.let { Text(it, color = c.error, style = MaterialTheme.typography.bodyMedium) }
        HulyButton("Simpan", viewModel::save, Modifier.fillMaxWidth(), loading = form.busy)
        if (viewModel.editing) {
            HulyButton(
                "Hapus transaksi", { deleting = true }, Modifier.fillMaxWidth(),
                kind = ButtonKind.SECONDARY, enabled = !form.busy,
            )
        }
    }

    if (picking) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = form.date.toEpochDay() * DAY_MILLIS)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton({
                    picker.selectedDateMillis?.let { millis ->
                        viewModel.change { it.copy(date = LocalDate.ofEpochDay(millis / DAY_MILLIS)) }
                    }
                    picking = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton({ picking = false }) { Text("Batal") } },
        ) { DatePicker(picker) }
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Hapus transaksi ini?") },
            confirmButton = {
                TextButton({
                    deleting = false
                    viewModel.delete()
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Batal") } },
        )
    }
}
