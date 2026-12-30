package com.huly.feature.growth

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.huly.core.Habit
import com.huly.core.currentStreak
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.SectionHeader
import java.time.LocalDate

@Composable
internal fun HabitsTab(habits: List<Habit>, onCheck: (Long, LocalDate, Boolean) -> Unit, onOpen: (Long) -> Unit) {
    val today = LocalDate.now()
    val (due, resting) = habits.partition { it.scheduledOn(today) }
    val done = due.count { today in it.checks }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HulyButton("Tambah kebiasaan", { onOpen(0) }, Modifier.fillMaxWidth())
        if (habits.isEmpty()) EmptyState("Belum ada kebiasaan", hint = "Mulai dari satu yang kecil")
        if (due.isNotEmpty()) {
            SectionHeader("Hari ini")
            Text(
                "$done dari ${due.size} selesai",
                color = Huly.colors.textPrimary, style = MaterialTheme.typography.bodyLarge,
            )
            HulyProgress(done.toFloat() / due.size, "$done dari ${due.size} kebiasaan selesai")
            due.forEach { habit ->
                val streak = currentStreak(habit, today)
                HabitRow(
                    habit.name,
                    detail = if (streak > 0) "$streak kali beruntun" else daysText(habit.days),
                    onOpen = { onOpen(habit.id) },
                    checked = today in habit.checks,
                    onCheck = { onCheck(habit.id, today, it) },
                )
            }
        }
        if (resting.isNotEmpty()) {
            SectionHeader("Bukan jadwal hari ini")
            resting.forEach { habit -> HabitRow(habit.name, daysText(habit.days), { onOpen(habit.id) }) }
        }
    }
}

@Composable
private fun HabitRow(
    name: String,
    detail: String,
    onOpen: () -> Unit,
    checked: Boolean = false,
    onCheck: ((Boolean) -> Unit)? = null,
) {
    val c = Huly.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onCheck != null) {
            Checkbox(checked, onCheck, Modifier.semantics { contentDescription = "Selesai: $name" })
        }
        Column(Modifier.weight(1f).clickable(onClickLabel = "Lihat riwayat", onClick = onOpen).padding(8.dp)) {
            Text(name, color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
            Text(detail, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}
