package com.huly.feature.islamic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.EmptyState
import com.huly.designsystem.ErrorState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulySearchField
import com.huly.designsystem.HulySurface
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.Skeleton

private val phrases = listOf("Subhanallah", "Alhamdulillah", "Allahu Akbar")
private val targets = listOf(33, 99)

@Composable
fun CollectionsTab(viewModel: IslamicViewModel) {
    var view by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        HulyTabs(listOf("Doa & Dzikir", "Tasbih"), view, { view = it }, Modifier.padding(horizontal = 24.dp))
        if (view == 0) DoaList(viewModel) else Tasbih(viewModel)
    }
}

@Composable
private fun DoaList(viewModel: IslamicViewModel) {
    val doa by viewModel.doa.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) { viewModel.loadDoa() }
    val c = Huly.colors

    HulySearchField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp))
    when (val state = doa) {
        Load.Loading -> Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            repeat(6) { Skeleton(Modifier.fillMaxWidth()) }
        }
        is Load.Failed -> ErrorState(state.message, viewModel::loadDoa)
        is Load.Ready -> {
            val matches = state.value.filter {
                it.title.contains(query, ignoreCase = true) || it.group.contains(query, ignoreCase = true)
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)) {
                if (matches.isEmpty()) item { EmptyState("Tidak ditemukan") }
                items(matches, key = { it.id }) { item ->
                    Column(
                        Modifier.fillMaxWidth()
                            .clickable { open = if (open == item.id) -1 else item.id }
                            .padding(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(item.title, color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(item.group, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                        if (open == item.id) {
                            Text(
                                item.arabic, Modifier.fillMaxWidth(), color = c.textPrimary,
                                style = TextStyle(
                                    fontSize = 24.sp, lineHeight = 48.sp,
                                    textAlign = TextAlign.Right, textDirection = TextDirection.Rtl,
                                ),
                            )
                            Text(item.latin, color = c.accent, style = MaterialTheme.typography.bodyMedium)
                            Text(item.meaning, color = c.textPrimary, style = MaterialTheme.typography.bodyLarge)
                            if (item.source.isNotBlank()) {
                                Text(item.source, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    HorizontalDivider(color = c.border)
                }
                item(key = "source") {
                    Text(
                        "Sumber: EQuran.id", Modifier.padding(vertical = 16.dp),
                        color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun Tasbih(viewModel: IslamicViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val c = Huly.colors
    val round = settings.tasbih % settings.tasbihTarget
    val shown = if (round == 0 && settings.tasbih > 0) settings.tasbihTarget else round

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        HulyTabs(phrases.map { it.substringBefore(' ') }, settings.tasbihPhrase.coerceIn(0, 2), { index ->
            viewModel.update { it.copy(tasbihPhrase = index) }
        })
        Text(phrases[settings.tasbihPhrase.coerceIn(0, 2)], color = c.textPrimary, style = MaterialTheme.typography.titleLarge)
        HulySurface(Modifier.size(220.dp), shape = CircleShape) {
            Box(
                Modifier.fillMaxSize().clickable(onClickLabel = "Hitung", role = Role.Button) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.update { it.copy(tasbih = it.tasbih + 1) }
                },
                contentAlignment = Alignment.Center,
            ) {
                Text("$shown", color = c.textPrimary, style = MaterialTheme.typography.displaySmall)
            }
        }
        Text("Total ${settings.tasbih}", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
        HulyTabs(targets.map { "Target $it" }, targets.indexOf(settings.tasbihTarget).coerceAtLeast(0), { index ->
            viewModel.update { it.copy(tasbihTarget = targets[index]) }
        })
        HulyButton("Ulangi dari nol", { viewModel.update { it.copy(tasbih = 0) } }, kind = ButtonKind.SECONDARY)
    }
}
