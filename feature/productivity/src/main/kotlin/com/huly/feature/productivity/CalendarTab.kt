package com.huly.feature.productivity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import com.huly.core.Task
import com.huly.core.agenda
import com.huly.core.busyDays
import com.huly.core.weekOf
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyIconButton
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.MonthCalendar
import com.huly.designsystem.R
import com.huly.designsystem.SectionHeader
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun CalendarTab(
    tasks: List<Task>,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    viewModel: ProductivityViewModel,
    onEdit: (Long, Long) -> Unit,
) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val c = Huly.colors

    @Composable
    fun day(date: LocalDate) {
        val items = agenda(tasks, date)
        if (items.isEmpty()) {
            Text("Kosong", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
        items.forEach { item ->
            TaskRow(
                item,
                onDone = { viewModel.setDone(item.task.id, item.day, it) },
                onOpen = { onEdit(item.task.id, -1) },
            )
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HulyTabs(listOf("Bulan", "Minggu"), mode, { mode = it })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            HulyIconButton(R.drawable.ic_chevron_left, "Sebelumnya", {
                onSelect(if (mode == 0) selected.minusMonths(1) else selected.minusWeeks(1))
            })
            HulyIconButton(R.drawable.ic_chevron, "Berikutnya", {
                onSelect(if (mode == 0) selected.plusMonths(1) else selected.plusWeeks(1))
            })
        }
        if (mode == 0) {
            val month = YearMonth.from(selected)
            val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
            MonthCalendar(month, selected, onSelect, marked = busyDays(tasks, days))
            SectionHeader(dayName(selected))
            day(selected)
        } else {
            weekOf(selected).forEach { date ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 40.dp)
                        .clickable(onClickLabel = "Pilih hari") { onSelect(date) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        dayName(date) + if (date == LocalDate.now()) " · hari ini" else "",
                        color = if (date == selected) c.accent else c.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                day(date)
            }
        }
    }
}
