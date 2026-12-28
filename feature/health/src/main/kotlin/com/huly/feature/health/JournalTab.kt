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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.core.sleepMinutes
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.SectionHeader

private const val HISTORY = 30

@Composable
internal fun JournalTab(state: HealthState, viewModel: HealthViewModel) {
    var sleeping by rememberSaveable { mutableStateOf(false) }
    /** "s" plus an epoch day, or "w" plus a workout id. */
    var removing by rememberSaveable { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HulyButton("Catat tidur", { sleeping = true }, Modifier.fillMaxWidth())

        SectionHeader("Tidur")
        if (state.sleep.isEmpty()) EmptyState("Belum ada catatan tidur")
        state.sleep.take(HISTORY).forEach {
            Entry(
                title = dayName(it.date),
                detail = "${clockText(it.bed)} - ${clockText(it.wake)}, " +
                    sleepQualities.getOrElse(it.quality - 1) { "" },
                value = durationText(sleepMinutes(it.bed, it.wake)),
                onRemove = { removing = "s${it.date.toEpochDay()}" },
            )
        }

        SectionHeader("Riwayat latihan")
        if (state.workouts.isEmpty()) EmptyState("Belum ada latihan")
        state.workouts.take(HISTORY).forEach {
            Entry(
                title = dayName(it.date),
                detail = "${it.exercises} gerakan, ${it.sets} set, ${it.effort.label}",
                value = "${it.minutes} menit",
                onRemove = { removing = "w${it.id}" },
            )
        }

        SectionHeader("Air minum")
        val drunk = state.water.filter { it.ml > 0 }
        if (drunk.isEmpty()) EmptyState("Belum ada catatan")
        drunk.take(7).forEach { Entry(title = dayName(it.date), detail = "", value = "${it.ml} ml", onRemove = null) }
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
    if (removing.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { removing = "" },
            title = { Text("Hapus catatan ini?") },
            confirmButton = {
                TextButton({
                    val key = removing.drop(1).toLong()
                    if (removing.startsWith("s")) {
                        state.sleep.firstOrNull { it.date.toEpochDay() == key }?.let { viewModel.deleteSleep(it.date) }
                    } else {
                        viewModel.deleteWorkout(key)
                    }
                    removing = ""
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton({ removing = "" }) { Text("Batal") } },
        )
    }
}

@Composable
private fun Entry(title: String, detail: String, value: String, onRemove: (() -> Unit)?) {
    val c = Huly.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
            if (detail.isNotEmpty()) Text(detail, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Text(value, color = c.textPrimary, style = MaterialTheme.typography.titleSmall)
        if (onRemove != null) TextButton(onRemove) { Text("Hapus") }
    }
}
