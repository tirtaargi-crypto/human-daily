package com.huly.feature.finance

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.BudgetLevel
import com.huly.core.TxType
import com.huly.core.budgetLevel
import com.huly.core.formatRupiah
import com.huly.core.parseAmount
import com.huly.core.summarize
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyDropdown
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.SectionHeader
import com.huly.domain.Budget
import com.huly.domain.SavingsGoal
import java.time.YearMonth

private const val NONE = "#none"
private const val NEW = "#new"

@Composable
internal fun BudgetTab(state: FinanceState, viewModel: FinanceViewModel) {
    val context = LocalContext.current
    val c = Huly.colors
    val message by viewModel.message.collectAsStateWithLifecycle()
    var budgetDialog by rememberSaveable { mutableStateOf(NONE) }
    var newGoal by rememberSaveable { mutableStateOf(false) }
    var openGoal by rememberSaveable { mutableLongStateOf(0L) }
    val month = YearMonth.now()
    val spending = summarize(state.transactions, month).expenseByCategory.associate { it.category to it.amount }

    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun askToNotify() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        message?.let { Text(it, color = c.error, style = MaterialTheme.typography.bodyMedium) }

        SectionHeader("Anggaran ${monthName(month)}")
        if (state.budgets.isEmpty()) EmptyState("Belum ada anggaran")
        state.budgets.forEach { budget ->
            val spent = spending[budget.category] ?: 0L
            val level = budgetLevel(spent, budget.limit)
            val color = when (level) {
                BudgetLevel.OVER -> c.error
                BudgetLevel.NEAR -> c.warning
                BudgetLevel.OK -> c.accent
            }
            val remaining = budget.limit - spent
            Meter(
                title = budget.category,
                detail = "${formatRupiah(spent)} dari ${formatRupiah(budget.limit)}",
                status = if (remaining >= 0) "Sisa ${formatRupiah(remaining)}" else "Lewat ${formatRupiah(-remaining)}",
                progress = spent.toFloat() / budget.limit,
                color = color,
                onClick = { budgetDialog = budget.category },
            )
        }
        HulyButton("Tambah anggaran", { budgetDialog = NEW }, kind = ButtonKind.SECONDARY)

        SectionHeader("Tabungan")
        if (state.goals.isEmpty()) EmptyState("Belum ada target tabungan")
        state.goals.forEach { goal ->
            val progress = goal.saved.toFloat() / goal.target
            Meter(
                title = goal.name,
                detail = "${formatRupiah(goal.saved)} dari ${formatRupiah(goal.target)}",
                status = if (goal.saved >= goal.target) "Tercapai" else "${(progress * 100).toInt()}%",
                progress = progress,
                color = c.accent,
                onClick = { openGoal = goal.id },
            )
        }
        HulyButton("Tambah tabungan", { newGoal = true }, kind = ButtonKind.SECONDARY)
    }

    if (budgetDialog != NONE) {
        val existing = state.budgets.firstOrNull { it.category == budgetDialog }
        val free = categoriesFor(TxType.EXPENSE, state.transactions)
            .filter { name -> state.budgets.none { it.category == name } }
        BudgetDialog(
            existing = existing,
            categories = free,
            onSave = { category, limit ->
                viewModel.setBudget(category, limit)
                askToNotify()
                budgetDialog = NONE
            },
            onRemove = {
                existing?.let { viewModel.removeBudget(it.category) }
                budgetDialog = NONE
            },
            onDismiss = { budgetDialog = NONE },
        )
    }
    if (newGoal) {
        GoalDialog(
            onSave = { name, target ->
                viewModel.addGoal(name, target)
                newGoal = false
            },
            onDismiss = { newGoal = false },
        )
    }
    state.goals.firstOrNull { it.id == openGoal }?.let { goal ->
        DepositDialog(
            goal = goal,
            onDeposit = {
                viewModel.deposit(goal.id, it)
                openGoal = 0L
            },
            onDelete = {
                viewModel.deleteGoal(goal.id)
                openGoal = 0L
            },
            onDismiss = { openGoal = 0L },
        )
    }
}

@Composable
private fun Meter(
    title: String,
    detail: String,
    status: String,
    progress: Float,
    color: Color,
    onClick: () -> Unit,
) {
    val c = Huly.colors
    Column(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Ubah", onClick = onClick).padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row {
            Text(title, Modifier.weight(1f), color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
            Text(status, color = c.textPrimary, style = MaterialTheme.typography.titleSmall)
        }
        HulyProgress(progress, "$title, $detail", color = color)
        Text(detail, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AmountField(value: String, onChange: (String) -> Unit, label: String) {
    HulyTextField(
        value = value,
        onValueChange = { text -> onChange(text.filter { it in '0'..'9' }.take(12)) },
        label = label,
        modifier = Modifier.fillMaxWidth(),
        placeholder = "0",
        keyboardType = KeyboardType.Number,
    )
    parseAmount(value)?.let {
        Text(formatRupiah(it), color = Huly.colors.textPrimary, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun BudgetDialog(
    existing: Budget?,
    categories: List<String>,
    onSave: (String, Long) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var amount by rememberSaveable { mutableStateOf(existing?.limit?.toString().orEmpty()) }
    val category = existing?.category ?: categories.getOrNull(selected)
    val limit = parseAmount(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(existing?.category ?: "Anggaran baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (existing == null) {
                    if (categories.isEmpty()) {
                        Text("Semua kategori sudah punya anggaran")
                    } else {
                        HulyDropdown(categories, selected.coerceIn(categories.indices), { selected = it })
                    }
                }
                AmountField(amount, { amount = it }, "Batas per bulan")
                if (existing != null) TextButton(onRemove) { Text("Hapus anggaran") }
            }
        },
        confirmButton = {
            TextButton(
                { if (category != null && limit != null) onSave(category, limit) },
                enabled = category != null && limit != null,
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun GoalDialog(onSave: (String, Long) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    val target = parseAmount(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tabungan baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HulyTextField(name, { name = it.take(40) }, "Nama", Modifier.fillMaxWidth())
                AmountField(amount, { amount = it }, "Target")
            }
        },
        confirmButton = {
            TextButton(
                { if (name.isNotBlank() && target != null) onSave(name, target) },
                enabled = name.isNotBlank() && target != null,
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun DepositDialog(goal: SavingsGoal, onDeposit: (Long) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var amount by rememberSaveable { mutableStateOf("") }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val value = parseAmount(amount)
    if (confirming) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Hapus ${goal.name}?") },
            text = { Text("Riwayat setoran ikut terhapus.") },
            confirmButton = { TextButton(onDelete) { Text("Hapus") } },
            dismissButton = { TextButton(onDismiss) { Text("Batal") } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(goal.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Terkumpul ${formatRupiah(goal.saved)}")
                AmountField(amount, { amount = it }, "Jumlah")
                TextButton({ confirming = true }) { Text("Hapus tabungan") }
            }
        },
        confirmButton = {
            TextButton({ value?.let(onDeposit) }, enabled = value != null) { Text("Setor") }
        },
        dismissButton = {
            TextButton({ value?.let { onDeposit(-it) } }, enabled = value != null && value <= goal.saved) {
                Text("Tarik")
            }
        },
    )
}
