package com.huly.feature.health

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.Effort
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.ScreenHeader

@Composable
fun SessionScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: SessionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var leaving by rememberSaveable { mutableStateOf(false) }
    var swapping by rememberSaveable { mutableStateOf(false) }
    val c = Huly.colors

    val view = LocalView.current
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }.getOrNull() }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            tone?.release()
        }
    }
    var heard by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(state.cue) {
        if (state.cue > heard) tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
        heard = state.cue
    }
    LaunchedEffect(state.closed) { if (state.closed) onBack() }
    BackHandler(enabled = !state.closed && !state.loading) {
        if (state.finished || state.doneSets == 0) onBack() else leaving = true
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(
            "Latihan",
            onBack = { if (state.finished || state.doneSets == 0) onBack() else leaving = true },
        )
        val item = state.current
        when {
            state.loading -> Text("Menyiapkan latihan", color = c.textSecondary)
            state.finished -> {
                Text("Selesai", color = c.textPrimary, style = MaterialTheme.typography.displaySmall)
                Text("${state.doneExercises.size} gerakan, ${state.doneSets} set", color = c.textSecondary)
                Text("Bagaimana rasanya?", color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
                Effort.entries.forEach { effort ->
                    HulyButton(effort.label, { viewModel.save(effort) }, Modifier.fillMaxWidth())
                }
                state.error?.let { Text(it, color = c.error) }
            }
            item != null -> {
                HulyProgress(
                    state.index.toFloat() / state.items.size,
                    "Gerakan ${state.index + 1} dari ${state.items.size}",
                )
                Text(
                    "Gerakan ${state.index + 1} dari ${state.items.size}, set ${state.set} dari ${item.sets}",
                    color = c.textSecondary, style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    item.exercise.name, color = c.textPrimary,
                    style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
                )
                ExerciseFigure(item.exercise.id, c.background, Modifier.fillMaxWidth().height(200.dp))
                if (state.resting) {
                    Text("Istirahat", color = c.textSecondary, style = MaterialTheme.typography.titleMedium)
                    Text("${state.seconds}", color = c.accent, style = MaterialTheme.typography.displayLarge)
                    HulyButton("Lewati istirahat", viewModel::endRest, Modifier.fillMaxWidth())
                } else {
                    if (item.exercise.timed) {
                        Text("${state.seconds}", color = c.textPrimary, style = MaterialTheme.typography.displayLarge)
                        Text("detik", color = c.textSecondary)
                        HulyButton(
                            if (state.running) "Jeda" else "Mulai hitung", viewModel::toggleTimer,
                            Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text("${item.amount}", color = c.textPrimary, style = MaterialTheme.typography.displayLarge)
                        Text("repetisi", color = c.textSecondary)
                        HulyButton("Selesai set", viewModel::completeSet, Modifier.fillMaxWidth())
                    }
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.exercise.steps.forEachIndexed { index, step ->
                        Text("${index + 1}. $step", color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(item.exercise.caution, color = c.warning, style = MaterialTheme.typography.bodyMedium)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HulyButton("Ganti", { swapping = true }, Modifier.weight(1f), kind = ButtonKind.SECONDARY)
                    HulyButton("Lewati", viewModel::skipExercise, Modifier.weight(1f), kind = ButtonKind.SECONDARY)
                }
                TextButton(viewModel::end) { Text("Akhiri latihan") }
            }
        }
    }

    if (swapping) {
        val options = viewModel.options()
        AlertDialog(
            onDismissRequest = { swapping = false },
            title = { Text("Gerakan pengganti") },
            text = {
                Column {
                    if (options.isEmpty()) Text("Tidak ada pengganti. Anda bisa melewatinya.")
                    options.forEach { exercise ->
                        TextButton({
                            viewModel.swap(exercise)
                            swapping = false
                        }) { Text(exercise.name) }
                    }
                }
            },
            confirmButton = { TextButton({ swapping = false }) { Text("Batal") } },
        )
    }
    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            title = { Text("Akhiri latihan?") },
            confirmButton = {
                TextButton({
                    leaving = false
                    viewModel.end()
                }) { Text("Akhiri") }
            },
            dismissButton = { TextButton({ leaving = false }) { Text("Lanjutkan") } },
        )
    }
}
