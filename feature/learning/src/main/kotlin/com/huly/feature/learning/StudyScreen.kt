package com.huly.feature.learning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.Grade
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.HulySurface
import com.huly.designsystem.ScreenHeader

@Composable
fun StudyScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: StudyViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = Huly.colors

    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(state.name.ifEmpty { "Flashcard" }, onBack = onBack)
        if (state.loading) return@Column
        val card = state.queue.firstOrNull()
        if (card == null) {
            if (state.total == 0) {
                EmptyState("Dek ini belum punya kartu")
            } else {
                EmptyState("Selesai", hint = "${state.total} kartu sudah diulang")
            }
            state.error?.let { Text(it, color = c.error) }
            HulyButton("Kembali", onBack, Modifier.fillMaxWidth())
            return@Column
        }
        HulyProgress(state.remembered.toFloat() / state.total, "${state.remembered} dari ${state.total} kartu")
        if (state.practice) {
            Text(
                "Belum ada kartu jatuh tempo. Latihan bebas tidak mengubah jadwal.",
                color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
            )
        }
        state.error?.let { Text(it, color = c.error, style = MaterialTheme.typography.bodyMedium) }
        HulySurface(Modifier.fillMaxWidth().weight(1f)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    card.front, color = c.textPrimary, style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                if (state.revealed) {
                    HorizontalDivider(color = c.border)
                    Text(
                        card.back, color = c.textPrimary, style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        if (state.revealed) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Grade.entries.forEach { grade ->
                    HulyButton(
                        grade.label, { viewModel.grade(grade) }, Modifier.weight(1f),
                        kind = if (grade == Grade.GOOD) ButtonKind.PRIMARY else ButtonKind.SECONDARY,
                    )
                }
            }
        } else {
            HulyButton("Lihat jawaban", viewModel::reveal, Modifier.fillMaxWidth())
        }
    }
}
