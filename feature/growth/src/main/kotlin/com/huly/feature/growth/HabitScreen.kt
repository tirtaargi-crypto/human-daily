package com.huly.feature.growth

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.Habit
import com.huly.core.bestStreak
import com.huly.core.currentStreak
import com.huly.core.habitRate
import com.huly.designsystem.DeleteButton
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.MonthCalendar
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: HabitViewModel = hiltViewModel()) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val habit by viewModel.stored.collectAsStateWithLifecycle()
    LaunchedEffect(form.closed) { if (form.closed) onBack() }

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(if (viewModel.id == 0L) "Kebiasaan baru" else "Kebiasaan", onBack = onBack)
        if (form.loading) return@Column
        HulyTextField(
            form.name, { value -> viewModel.change { it.copy(name = value.take(60)) } }, "Nama",
            Modifier.fillMaxWidth(), placeholder = "Mis. Baca 10 halaman",
        )
        SectionHeader("Hari")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOfWeek.entries.forEach { day ->
                FilterChip(
                    day in form.days,
                    { viewModel.change { it.copy(days = if (day in it.days) it.days - day else it.days + day) } },
                    { Text(shortDay(day)) },
                )
            }
        }
        form.error?.let { Text(it, color = Huly.colors.error) }
        HulyButton(
            "Simpan", viewModel::save, Modifier.fillMaxWidth(),
            enabled = form.name.isNotBlank() && form.days.isNotEmpty() && !form.busy, loading = form.busy,
        )
        habit?.let {
            History(it, viewModel::toggle)
            DeleteButton(
                "Hapus kebiasaan", "Hapus kebiasaan ini?", viewModel::delete, detail = "Riwayatnya ikut terhapus.",
            )
        }
    }
}

@Composable
private fun History(habit: Habit, onToggle: (LocalDate) -> Unit) {
    val today = LocalDate.now()
    /** Months since year zero. */
    var shown by rememberSaveable { mutableLongStateOf(today.year * 12L + today.monthValue - 1) }
    val month = YearMonth.of((shown / 12).toInt(), (shown % 12).toInt() + 1)
    val (done, planned) = habitRate(habit, today)

    SectionHeader("Riwayat")
    Row(Modifier.fillMaxWidth()) {
        Stat("Beruntun", "${currentStreak(habit, today)}", Modifier.weight(1f))
        Stat("Terbaik", "${bestStreak(habit, today)}", Modifier.weight(1f))
        Stat("30 hari terakhir", if (planned == 0) "-" else "$done/$planned", Modifier.weight(1f))
    }
    MonthArrows({ shown-- }, { shown++ }, canGoForward = month.isBefore(YearMonth.from(today)))
    MonthCalendar(
        month, selected = null, onSelect = { if (!it.isAfter(today)) onToggle(it) }, marked = habit.checks,
    )
    Text(
        "Titik berarti selesai. Ketuk tanggal untuk menandai atau membatalkan.",
        color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Huly.colors.textPrimary, style = MaterialTheme.typography.headlineMedium)
        Text(label, color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}
