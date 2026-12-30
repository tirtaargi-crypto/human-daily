package com.huly.feature.productivity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.Priority
import com.huly.core.REMINDER_CHOICES
import com.huly.core.Repeat
import com.huly.core.Subtask
import com.huly.core.Task
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader
import java.time.LocalDate

private const val DAY_MILLIS = 86_400_000L

@Composable
fun TaskScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: TaskEditViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onBack() }

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val task = state.task
        ScreenHeader(if (task?.id == 0L) "Tugas baru" else "Ubah tugas", onBack = onBack)
        if (task != null) {
            Form(task, viewModel)
            state.error?.let { Text(it, color = Huly.colors.error) }
            HulyButton(
                "Simpan", viewModel::save, Modifier.fillMaxWidth(),
                enabled = task.title.isNotBlank() && !state.busy, loading = state.busy,
            )
            if (task.id != 0L) DeleteButton(viewModel::delete)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Form(task: Task, viewModel: TaskEditViewModel) {
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    var newPart by rememberSaveable { mutableStateOf("") }

    HulyTextField(
        task.title, { value -> viewModel.change { it.copy(title = value.take(120)) } }, "Judul",
        Modifier.fillMaxWidth(),
    )
    HulyTextField(
        task.note, { value -> viewModel.change { it.copy(note = value.take(1000)) } }, "Catatan",
        Modifier.fillMaxWidth(), lines = 3,
    )

    SectionHeader("Waktu")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HulyButton(
            task.date?.let { dayName(it) + " " + it.year } ?: "Pilih tanggal", { pickingDate = true },
            Modifier.weight(1f), kind = ButtonKind.SECONDARY,
        )
        HulyButton(
            task.time?.let { clockText(it) } ?: "Pilih jam", { pickingTime = true },
            Modifier.weight(1f), kind = ButtonKind.SECONDARY,
        )
    }
    Row {
        if (task.date != null) {
            TextButton({ viewModel.change { it.copy(date = null, repeat = Repeat.NONE, remind = null) } }) {
                Text("Tanpa tanggal")
            }
        }
        if (task.time != null) {
            TextButton({ viewModel.change { it.copy(time = null) } }) { Text("Tanpa jam") }
        }
    }

    SectionHeader("Prioritas")
    Chips(Priority.entries.map { it.label }, task.priority.ordinal) { index ->
        viewModel.change { it.copy(priority = Priority.entries[index]) }
    }

    if (task.date != null) {
        SectionHeader("Pengulangan")
        Chips(Repeat.entries.map { it.label }, task.repeat.ordinal) { index ->
            viewModel.change { it.copy(repeat = Repeat.entries[index]) }
        }
        SectionHeader("Pengingat")
        val offsets = listOf<Int?>(null) + REMINDER_CHOICES.map { it.first }
        Chips(listOf("Tidak") + REMINDER_CHOICES.map { it.second }, offsets.indexOf(task.remind)) { index ->
            viewModel.change { it.copy(remind = offsets[index]) }
        }
        if (task.remind != null) {
            if (task.time == null) {
                Text(
                    "Tanpa jam, pengingat memakai pukul 08.00.",
                    color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodySmall,
                )
            }
            ReminderPermissions()
        }
    }

    SectionHeader("Subtugas")
    task.subtasks.forEachIndexed { index, part ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                part.done,
                { done ->
                    viewModel.change { old ->
                        old.copy(subtasks = old.subtasks.mapIndexed { i, s -> if (i == index) s.copy(done = done) else s })
                    }
                },
                Modifier.semantics { contentDescription = "Selesai: ${part.title}" },
            )
            Text(part.title, Modifier.weight(1f), color = Huly.colors.textPrimary)
            TextButton({
                viewModel.change { old -> old.copy(subtasks = old.subtasks.filterIndexed { i, _ -> i != index }) }
            }) { Text("Hapus") }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HulyTextField(newPart, { newPart = it.take(120) }, "Subtugas baru", Modifier.weight(1f))
        TextButton(
            {
                val title = newPart.trim()
                viewModel.change { it.copy(subtasks = it.subtasks + Subtask(0, title, false)) }
                newPart = ""
            },
            enabled = newPart.isNotBlank() && task.subtasks.size < 30,
        ) { Text("Tambah") }
    }

    if (pickingDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = (task.date ?: LocalDate.now()).toEpochDay() * DAY_MILLIS,
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton({
                    picker.selectedDateMillis?.let { millis ->
                        viewModel.change { it.copy(date = LocalDate.ofEpochDay(millis / DAY_MILLIS)) }
                    }
                    pickingDate = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton({ pickingDate = false }) { Text("Batal") } },
        ) { DatePicker(picker) }
    }
    if (pickingTime) {
        val picker = rememberTimePickerState(
            initialHour = (task.time ?: 8 * 60) / 60,
            initialMinute = (task.time ?: 0) % 60,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text("Jam") },
            text = { TimeInput(picker) },
            confirmButton = {
                TextButton({
                    viewModel.change { it.copy(time = picker.hour * 60 + picker.minute) }
                    pickingTime = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton({ pickingTime = false }) { Text("Batal") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(labels: List<String>, selected: Int, onClick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { index, label ->
            FilterChip(selected == index, { onClick(index) }, { Text(label) })
        }
    }
}

@Composable
private fun DeleteButton(onDelete: () -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    TextButton({ asking = true }) { Text("Hapus tugas", color = Huly.colors.error) }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("Hapus tugas ini?") },
            text = { Text("Pengulangan dan subtugasnya ikut terhapus.") },
            confirmButton = {
                TextButton({
                    asking = false
                    onDelete()
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton({ asking = false }) { Text("Batal") } },
        )
    }
}
