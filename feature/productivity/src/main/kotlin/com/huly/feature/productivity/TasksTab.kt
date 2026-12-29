package com.huly.feature.productivity

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.core.Occurrence
import com.huly.core.Priority
import com.huly.core.Repeat
import com.huly.core.Task
import com.huly.core.occursOn
import com.huly.designsystem.EmptyState
import com.huly.designsystem.HulyTabs
import java.time.LocalDate

@Composable
internal fun TasksTab(tasks: List<Task>, viewModel: ProductivityViewModel, onEdit: (Long, Long) -> Unit) {
    var finished by rememberSaveable { mutableIntStateOf(0) }
    /** 0 for all, otherwise a priority from high to low. */
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val priorities = Priority.entries.reversed()
    val today = LocalDate.now()

    val shown = tasks
        .filter { (it.repeat == Repeat.NONE && it.doneDates.isNotEmpty()) == (finished == 1) }
        .filter { filter == 0 || it.priority == priorities[filter - 1] }
        .sortedWith(compareBy<Task> { it.date ?: LocalDate.MAX }.thenByDescending { it.priority }.thenBy { it.id })

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item { HulyTabs(listOf("Aktif", "Selesai"), finished, { finished = it }) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf("Semua") + priorities.map { it.label }).forEachIndexed { index, label ->
                    FilterChip(filter == index, { filter = index }, { Text(label) })
                }
            }
        }
        if (shown.isEmpty()) {
            item { EmptyState(if (finished == 1) "Belum ada yang selesai" else "Tidak ada tugas", hint = null) }
        }
        items(shown, key = { it.id }) { task ->
            val once = task.repeat == Repeat.NONE
            val day = if (once) task.date ?: today else today
            TaskRow(
                Occurrence(task, day),
                onDone = { viewModel.setDone(task.id, day, it) },
                onOpen = { onEdit(task.id, -1) },
                showDay = once,
                tickable = once || task.occursOn(today),
            )
        }
    }
}
