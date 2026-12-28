package com.huly.feature.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.core.sleepMinutes
import com.huly.domain.SleepLog
import java.time.LocalDate

internal val sleepQualities = listOf("Kurang", "Cukup", "Nyenyak")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SleepDialog(onSave: (SleepLog) -> Unit, onDismiss: () -> Unit) {
    val bed = rememberTimePickerState(initialHour = 22, initialMinute = 0, is24Hour = true)
    val wake = rememberTimePickerState(initialHour = 5, initialMinute = 0, is24Hour = true)
    var daysAgo by rememberSaveable { mutableIntStateOf(0) }
    var quality by rememberSaveable { mutableIntStateOf(2) }
    val bedMinutes = bed.hour * 60 + bed.minute
    val wakeMinutes = wake.hour * 60 + wake.minute
    val length = sleepMinutes(bedMinutes, wakeMinutes)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat tidur") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Bangun hari ini", "Bangun kemarin").forEachIndexed { index, label ->
                        FilterChip(daysAgo == index, { daysAgo = index }, { Text(label) })
                    }
                }
                Text("Mulai tidur")
                TimeInput(bed)
                Text("Bangun")
                TimeInput(wake)
                Text("Lama tidur ${durationText(length)}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sleepQualities.forEachIndexed { index, label ->
                        FilterChip(quality == index + 1, { quality = index + 1 }, { Text(label) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                {
                    val date = LocalDate.now().minusDays(daysAgo.toLong())
                    onSave(SleepLog(date, bedMinutes, wakeMinutes, quality))
                },
                enabled = length > 0,
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Batal") } },
    )
}
