package com.huly.feature.learning

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.Flashcard
import com.huly.core.dueCards
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.DeleteButton
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.ScreenHeader
import java.time.LocalDate

private const val NO_CARD = -1L

@Composable
fun DeckScreen(
    onBack: () -> Unit,
    onStudy: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DeckViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onBack() }
    var renaming by rememberSaveable { mutableStateOf(false) }
    /** The card in the editor: 0 for a new one. */
    var editing by rememberSaveable { mutableLongStateOf(NO_CARD) }
    val deck = state.deck ?: return
    val due = dueCards(deck.cards, LocalDate.now()).size

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScreenHeader(
                    deck.name, subtitle = "${deck.cards.size} kartu · $due siap diulang", onBack = onBack,
                    actions = { TextButton({ renaming = true }) { Text("Ubah") } },
                )
                message?.let { Text(it, color = Huly.colors.error) }
                if (deck.cards.isNotEmpty()) {
                    HulyButton(
                        if (due > 0) "Mulai mengulang" else "Latihan bebas", onStudy, Modifier.fillMaxWidth(),
                    )
                }
                HulyButton("Tambah kartu", { editing = 0 }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
            }
        }
        if (deck.cards.isEmpty()) item { EmptyState("Belum ada kartu") }
        items(deck.cards, key = { it.id }) { card ->
            Column(
                Modifier.fillMaxWidth().clickable(onClickLabel = "Ubah kartu") { editing = card.id }
                    .padding(vertical = 12.dp),
            ) {
                Text(
                    card.front, color = Huly.colors.textPrimary, style = MaterialTheme.typography.titleMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    card.back, color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            HorizontalDivider(color = Huly.colors.border)
        }
        item {
            DeleteButton(
                "Hapus dek", "Hapus dek ini?", viewModel::delete, detail = "Semua kartunya ikut terhapus.",
            )
        }
    }

    if (renaming) NameDialog("Ubah nama", deck.name, { renaming = false }, viewModel::rename)
    if (editing != NO_CARD) {
        val card = deck.cards.firstOrNull { it.id == editing }
        CardDialog(
            card, onDismiss = { editing = NO_CARD },
            onSave = viewModel::saveCard, onDelete = viewModel::deleteCard,
        )
    }
}

@Composable
private fun CardDialog(
    card: Flashcard?,
    onDismiss: () -> Unit,
    onSave: (Flashcard) -> Unit,
    onDelete: (Flashcard) -> Unit,
) {
    var front by rememberSaveable { mutableStateOf(card?.front.orEmpty()) }
    var back by rememberSaveable { mutableStateOf(card?.back.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (card == null) "Kartu baru" else "Ubah kartu") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HulyTextField(front, { front = it.take(500) }, "Depan (pertanyaan)", Modifier.fillMaxWidth(), lines = 2)
                HulyTextField(back, { back = it.take(1000) }, "Belakang (jawaban)", Modifier.fillMaxWidth(), lines = 3)
                if (card != null) {
                    TextButton({
                        onDelete(card)
                        onDismiss()
                    }) { Text("Hapus kartu", color = Huly.colors.error) }
                }
            }
        },
        confirmButton = {
            TextButton(
                {
                    onSave(card?.copy(front = front, back = back) ?: Flashcard(front = front, back = back))
                    onDismiss()
                },
                enabled = front.isNotBlank() && back.isNotBlank(),
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Batal") } },
    )
}
