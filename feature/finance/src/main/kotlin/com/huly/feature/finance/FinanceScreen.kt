package com.huly.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.designsystem.EmptyState
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.Skeleton
import java.time.YearMonth

@Composable
fun FinanceScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FinanceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var offset by rememberSaveable { mutableLongStateOf(0L) }
    val month = YearMonth.now().plusMonths(offset)

    Column(modifier.fillMaxSize()) {
        ScreenHeader("Keuangan", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), onBack = onBack)
        HulyTabs(
            listOf("Ringkasan", "Transaksi", "Anggaran"), tab, { tab = it },
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        Box(Modifier.weight(1f)) {
            when {
                state.loading -> Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    repeat(5) { Skeleton(Modifier.fillMaxWidth()) }
                }
                state.failed -> EmptyState("Data keuangan gagal dibuka", hint = "Tutup lalu buka lagi aplikasinya")
                tab == 0 -> OverviewTab(state, month) { offset += it }
                tab == 1 -> TransactionsTab(state, month, { offset += it }, onEdit)
                else -> BudgetTab(state, viewModel)
            }
        }
        if (tab != 2) {
            HulyButton(
                "Catat transaksi", { onEdit(0L) },
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                enabled = !state.loading && !state.failed,
            )
        }
    }
}
