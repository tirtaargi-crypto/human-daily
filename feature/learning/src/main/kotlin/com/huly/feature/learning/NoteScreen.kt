package com.huly.feature.learning

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.designsystem.DeleteButton
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.ScreenHeader

@Composable
fun NoteScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: NoteViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val labels by viewModel.labels.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onBack() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.persist() }
    BackHandler(onBack = viewModel::close)

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val note = state.note
        ScreenHeader("Catatan", subtitle = "Tersimpan otomatis", onBack = viewModel::close)
        state.error?.let { Text(it, color = Huly.colors.error, style = MaterialTheme.typography.bodyMedium) }
        if (note == null) return@Column
        HulyTextField(
            note.title, { value -> viewModel.change { it.copy(title = value.take(120)) } }, "Judul",
            Modifier.fillMaxWidth(),
        )
        HulyTextField(
            note.body, { value -> viewModel.change { it.copy(body = value.take(10_000)) } }, "Isi",
            Modifier.fillMaxWidth(), lines = 10,
        )
        HulyTextField(
            note.label, { value -> viewModel.change { it.copy(label = value.take(30)) } }, "Label",
            Modifier.fillMaxWidth(), placeholder = "Opsional, mis. Kuliah",
        )
        if (labels.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEach { name ->
                    FilterChip(
                        note.label.equals(name, ignoreCase = true),
                        { viewModel.change { it.copy(label = name) } },
                        { Text(name) },
                    )
                }
            }
        }
        FilterChip(note.pinned, { viewModel.change { it.copy(pinned = !it.pinned) } }, { Text("Sematkan di atas") })
        if (note.id != 0L) DeleteButton("Hapus catatan", "Hapus catatan ini?", viewModel::delete)
    }
}
