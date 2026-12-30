package com.huly.feature.growth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.Mood
import com.huly.designsystem.DeleteButton
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: EntryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onBack() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.persist() }
    BackHandler(onBack = viewModel::close)

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val entry = state.entry
        ScreenHeader(
            entry?.let { dayName(it.date) } ?: "Jurnal", subtitle = "Tersimpan otomatis", onBack = viewModel::close,
        )
        state.error?.let { Text(it, color = Huly.colors.error, style = MaterialTheme.typography.bodyMedium) }
        if (entry == null) return@Column
        SectionHeader("Suasana hati")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Mood.entries.forEach { mood ->
                FilterChip(
                    entry.mood == mood,
                    { viewModel.change { it.copy(mood = mood.takeIf { picked -> picked != it.mood }) } },
                    { Text(mood.label) },
                )
            }
        }
        HulyTextField(
            entry.story, { value -> viewModel.change { it.copy(story = value.take(5000)) } }, "Cerita hari ini",
            Modifier.fillMaxWidth(), lines = 6,
        )
        SectionHeader("Refleksi")
        HulyTextField(
            entry.wentWell, { value -> viewModel.change { it.copy(wentWell = value.take(1000)) } },
            "Yang berjalan baik", Modifier.fillMaxWidth(), lines = 2,
        )
        HulyTextField(
            entry.improve, { value -> viewModel.change { it.copy(improve = value.take(1000)) } },
            "Yang ingin diperbaiki", Modifier.fillMaxWidth(), lines = 2,
        )
        if (state.saved) DeleteButton("Hapus jurnal", "Hapus jurnal hari ini?", viewModel::delete)
    }
}
