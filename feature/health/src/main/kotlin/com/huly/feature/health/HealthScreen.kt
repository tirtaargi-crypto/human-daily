package com.huly.feature.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.Skeleton

@Composable
fun HealthScreen(
    onBack: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HealthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier.fillMaxSize()) {
        ScreenHeader("Kesehatan", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), onBack = onBack)
        HulyTabs(
            listOf("Ringkasan", "Latihan", "Jurnal"), tab, { tab = it },
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        message?.let {
            Text(
                it, Modifier.padding(horizontal = 24.dp),
                color = Huly.colors.error, style = MaterialTheme.typography.bodyMedium,
            )
        }
        Box(Modifier.weight(1f)) {
            when {
                state.loading -> Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    repeat(5) { Skeleton(Modifier.fillMaxWidth()) }
                }
                state.failed -> EmptyState("Data kesehatan gagal dibuka", hint = "Tutup lalu buka lagi aplikasinya")
                tab == 0 -> SummaryTab(state, settings, viewModel)
                tab == 1 -> WorkoutTab(state, settings, viewModel, onStart)
                else -> JournalTab(state, viewModel)
            }
        }
    }
}
