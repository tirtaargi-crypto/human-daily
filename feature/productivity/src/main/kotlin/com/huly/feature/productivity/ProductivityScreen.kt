package com.huly.feature.productivity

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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyIconButton
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.R
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.Skeleton
import java.time.LocalDate

/** [onEdit] takes a task id (0 for a new task) and, for a new one, its day as an epoch day or -1. */
@Composable
fun ProductivityScreen(
    onBack: () -> Unit,
    onEdit: (id: Long, day: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProductivityViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            "Produktivitas", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), onBack = onBack,
            actions = {
                HulyIconButton(R.drawable.ic_add, "Tambah tugas", {
                    val day = when (tab) {
                        0 -> LocalDate.now().toEpochDay()
                        1 -> selected
                        else -> -1L
                    }
                    onEdit(0, day)
                })
            },
        )
        HulyTabs(
            listOf("Hari ini", "Kalender", "Tugas"), tab, { tab = it },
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
                state.failed -> EmptyState("Tugas gagal dibuka", hint = "Tutup lalu buka lagi aplikasinya")
                tab == 0 -> TodayTab(state.tasks, viewModel, onEdit)
                tab == 1 -> CalendarTab(
                    state.tasks, LocalDate.ofEpochDay(selected), { selected = it.toEpochDay() }, viewModel, onEdit,
                )
                else -> TasksTab(state.tasks, viewModel, onEdit)
            }
        }
    }
}
