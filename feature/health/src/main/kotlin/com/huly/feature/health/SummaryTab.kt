package com.huly.feature.health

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.huly.core.sleepMinutes
import com.huly.core.weekOf
import com.huly.designsystem.BarChart
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.HulySurface
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.SectionHeader
import com.huly.domain.HealthSettings
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
internal fun SummaryTab(state: HealthState, settings: HealthSettings, viewModel: HealthViewModel) {
    val c = Huly.colors
    val today = LocalDate.now()
    var editing by rememberSaveable { mutableStateOf(false) }
    var sleeping by rememberSaveable { mutableStateOf(false) }
    val drunk = state.water.firstOrNull { it.date == today }?.ml ?: 0
    val week = weekOf(today)
    val thisWeek = state.workouts.filter { it.date >= week.first() && it.date <= week.last() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HulySurface(Modifier.fillMaxWidth(), color = c.accentSoft) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Air minum hari ini", color = c.textSecondary, style = MaterialTheme.typography.labelMedium)
                Text("$drunk ml", color = c.textPrimary, style = MaterialTheme.typography.displaySmall)
                HulyProgress(
                    drunk.toFloat() / settings.waterTargetMl,
                    "$drunk dari ${settings.waterTargetMl} mililiter",
                )
                TextButton({ editing = true }) { Text("Target Anda ${settings.waterTargetMl} ml") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HulyButton("+250 ml", { viewModel.addWater(250) }, Modifier.weight(1f))
                    HulyButton(
                        "-250 ml", { viewModel.addWater(-250) }, Modifier.weight(1f),
                        kind = ButtonKind.SECONDARY, enabled = drunk > 0,
                    )
                }
            }
        }

        SectionHeader("Tidur")
        val last = state.sleep.firstOrNull()
        if (last == null) {
            Text("Belum ada catatan tidur", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                durationText(sleepMinutes(last.bed, last.wake)),
                color = c.textPrimary, style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                "${dayName(last.date)}, ${clockText(last.bed)} sampai ${clockText(last.wake)}",
                color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
            )
        }
        HulyButton("Catat tidur", { sleeping = true }, kind = ButtonKind.SECONDARY)

        SectionHeader("Latihan minggu ini")
        Text(
            "${thisWeek.size} sesi, ${thisWeek.sumOf { it.minutes }} menit",
            color = c.textPrimary, style = MaterialTheme.typography.titleLarge,
        )
        if (thisWeek.isNotEmpty()) {
            val bars = week.map { day ->
                day.dayOfWeek.getDisplayName(TextStyle.SHORT, IndonesianLocale) to
                    thisWeek.filter { it.date == day }.sumOf { it.minutes }.toFloat()
            }
            BarChart(bars, bars.joinToString { "${it.first} ${it.second.toInt()} menit" })
        }
    }

    if (sleeping) {
        SleepDialog(
            onSave = {
                viewModel.saveSleep(it)
                sleeping = false
            },
            onDismiss = { sleeping = false },
        )
    }
    if (editing) {
        var text by rememberSaveable { mutableStateOf(settings.waterTargetMl.toString()) }
        val value = text.toIntOrNull()?.takeIf { it in 500..6000 }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Target air per hari") },
            text = {
                HulyTextField(
                    text, { new -> text = new.filter { it in '0'..'9' }.take(4) }, "Mililiter (500-6000)",
                    Modifier.fillMaxWidth(), keyboardType = KeyboardType.Number,
                )
            },
            confirmButton = {
                TextButton(
                    {
                        value?.let { target -> viewModel.update { it.copy(waterTargetMl = target) } }
                        editing = false
                    },
                    enabled = value != null,
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton({ editing = false }) { Text("Batal") } },
        )
    }
}
