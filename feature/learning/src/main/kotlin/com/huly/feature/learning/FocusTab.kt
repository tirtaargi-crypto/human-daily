package com.huly.feature.learning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.FocusSession
import com.huly.core.Phase
import com.huly.core.PomodoroConfig
import com.huly.core.countdownText
import com.huly.core.focusByDay
import com.huly.designsystem.BarChart
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.SectionHeader
import java.time.LocalDate
import java.time.format.TextStyle
import kotlinx.coroutines.delay

@Composable
internal fun FocusTab(sessions: List<FocusSession>, viewModel: FocusViewModel = hiltViewModel()) {
    val timer by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var setting by rememberSaveable { mutableStateOf(false) }
    val c = Huly.colors

    LaunchedEffect(timer.endsAt) {
        while (timer.running) {
            now = System.currentTimeMillis()
            if (timer.isDue(now)) {
                PomodoroAlarm.refresh(context)
                break
            }
            delay(250)
        }
    }
    val length = timer.minutes * 60_000L
    // The clock read may be a moment old right after a start.
    val remaining = timer.remaining(now).coerceAtMost(length)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(timer.phase.label, color = c.textSecondary, style = MaterialTheme.typography.titleMedium)
        Text(countdownText(remaining), color = c.textPrimary, style = MaterialTheme.typography.displayLarge)
        HulyProgress(1f - remaining.toFloat() / length, "Waktu berjalan")
        Text(
            "Sesi fokus ${timer.round} dari ${timer.config.rounds} menuju istirahat panjang",
            color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
        )
        if (timer.phase == Phase.FOCUS) {
            HulyTextField(
                timer.label, viewModel::setLabel, "Fokus pada", Modifier.fillMaxWidth(),
                placeholder = "Opsional, mis. Bab 3",
            )
        }
        HulyButton(
            when {
                timer.running -> "Jeda"
                timer.paused -> "Lanjutkan"
                else -> "Mulai"
            },
            if (timer.running) viewModel::pause else viewModel::start,
            Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HulyButton(
                "Ulangi", viewModel::reset, Modifier.weight(1f),
                kind = ButtonKind.SECONDARY, enabled = !timer.idle,
            )
            HulyButton("Lewati", viewModel::skip, Modifier.weight(1f), kind = ButtonKind.SECONDARY)
        }
        if (timer.idle) TextButton({ setting = true }) { Text("Atur durasi") }
        TimerPermissions()

        val today = LocalDate.now()
        val todays = sessions.filter { it.date == today }
        SectionHeader("Waktu fokus", Modifier.fillMaxWidth())
        Text(
            if (todays.isEmpty()) "Hari ini belum ada sesi selesai"
            else "Hari ini ${todays.sumOf { it.minutes }} menit dalam ${todays.size} sesi",
            Modifier.fillMaxWidth(), color = c.textPrimary, style = MaterialTheme.typography.bodyLarge,
        )
        val week = focusByDay(sessions, today)
        if (week.any { it.second > 0 }) {
            BarChart(
                week.map { (day, minutes) ->
                    day.dayOfWeek.getDisplayName(TextStyle.SHORT, IndonesianLocale) to minutes.toFloat()
                },
                "Menit fokus 7 hari terakhir: " + week.joinToString { it.second.toString() },
            )
        }
    }

    if (setting) DurationDialog(timer.config, viewModel::setConfig) { setting = false }
}

@Composable
private fun DurationDialog(config: PomodoroConfig, onChange: (PomodoroConfig) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Durasi (menit)") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Choices("Fokus", listOf(15, 25, 45, 50), config.focus) { onChange(config.copy(focus = it)) }
                Choices("Istirahat", listOf(3, 5, 10), config.shortBreak) { onChange(config.copy(shortBreak = it)) }
                Choices("Istirahat panjang", listOf(15, 20, 30), config.longBreak) {
                    onChange(config.copy(longBreak = it))
                }
                Choices("Sesi sebelum istirahat panjang", listOf(2, 3, 4, 6), config.rounds) {
                    onChange(config.copy(rounds = it))
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Selesai") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(title: String, values: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    SectionHeader(title)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { FilterChip(selected == it, { onSelect(it) }, { Text("$it") }) }
    }
}
