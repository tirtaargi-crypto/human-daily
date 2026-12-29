package com.huly.feature.productivity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.core.Occurrence
import com.huly.core.Task
import com.huly.core.agenda
import com.huly.core.nextReminder
import com.huly.core.overdue
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.SectionHeader
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
internal fun TodayTab(tasks: List<Task>, viewModel: ProductivityViewModel, onEdit: (Long, Long) -> Unit) {
    val c = Huly.colors
    val today = LocalDate.now()
    val late = overdue(tasks, today)
    val (timed, untimed) = agenda(tasks, today).partition { it.task.time != null }

    @Composable
    fun rows(items: List<Occurrence>, showDay: Boolean = false) {
        items.forEach { item ->
            TaskRow(
                item,
                onDone = { viewModel.setDone(item.task.id, item.day, it) },
                onOpen = { onEdit(item.task.id, -1) },
                showDay = showDay,
                onSubtask = viewModel::setSubtask,
            )
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(dayName(today), color = c.textPrimary, style = MaterialTheme.typography.headlineMedium)
        if (tasks.any { it.remind != null }) ReminderPermissions()

        if (late.isNotEmpty()) {
            SectionHeader("Terlambat")
            rows(late, showDay = true)
        }
        if (timed.isNotEmpty()) {
            SectionHeader("Jadwal")
            rows(timed)
        }
        if (untimed.isNotEmpty()) {
            SectionHeader("Tanpa jam")
            rows(untimed)
        }
        if (late.isEmpty() && timed.isEmpty() && untimed.isEmpty()) {
            EmptyState("Tidak ada tugas hari ini", hint = "Tekan + untuk menambah")
        }

        nextReminder(tasks, LocalDateTime.now())?.let { next ->
            SectionHeader("Pengingat berikutnya")
            Text(next.occurrence.task.title, color = c.textPrimary, style = MaterialTheme.typography.bodyLarge)
            Text(
                "${dayName(next.at.toLocalDate())}, ${clockText(next.at.hour * 60 + next.at.minute)}",
                color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
