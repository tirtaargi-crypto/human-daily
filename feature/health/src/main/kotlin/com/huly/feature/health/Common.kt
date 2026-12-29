package com.huly.feature.health

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.core.Exercise
import com.huly.core.PlannedExercise
import com.huly.core.alternatives
import com.huly.core.HealthProfile
import com.huly.designsystem.Huly
import com.huly.designsystem.IndonesianLocale
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", IndonesianLocale)

internal fun dayName(date: LocalDate): String = date.format(dayFormat)

internal fun clockText(minutesOfDay: Int): String = "%02d.%02d".format(minutesOfDay / 60, minutesOfDay % 60)

internal fun durationText(minutes: Int): String = "${minutes / 60} j ${minutes % 60} m"

internal fun target(item: PlannedExercise): String =
    "${item.sets} × ${item.amount}" + if (item.exercise.timed) " detik" else ""

@Composable
internal fun ExerciseDialog(exercise: Exercise, profile: HealthProfile, onDismiss: () -> Unit) {
    val c = Huly.colors
    val others = alternatives(exercise, profile).joinToString { it.name }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exercise.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${exercise.pattern.label}, ${exercise.level.label}",
                    color = c.textSecondary, style = MaterialTheme.typography.labelMedium,
                )
                ExerciseFigure(exercise.id, AlertDialogDefaults.containerColor, Modifier.fillMaxWidth().height(200.dp))
                exercise.steps.forEachIndexed { index, step -> Text("${index + 1}. $step") }
                Text(exercise.caution, color = c.warning)
                if (others.isNotEmpty()) {
                    Text("Alternatif: $others", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Tutup") } },
    )
}
