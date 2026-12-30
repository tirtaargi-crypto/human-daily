package com.huly.feature.learning

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huly.core.Note
import com.huly.core.noteLabels
import com.huly.core.visibleNotes
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulySearchField
import com.huly.designsystem.IndonesianLocale
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val noteDate = DateTimeFormatter.ofPattern("d MMM yyyy", IndonesianLocale)

@Composable
internal fun NotesTab(notes: List<Note>, onOpen: (Long) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    /** Empty means every label. */
    var label by rememberSaveable { mutableStateOf("") }
    val labels = noteLabels(notes)
    // The chosen label disappears when its last note is changed.
    val chosen = labels.firstOrNull { it.equals(label, ignoreCase = true) }
    val shown = visibleNotes(notes, query, chosen)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HulyButton("Tulis catatan", { onOpen(0) }, Modifier.fillMaxWidth())
                if (notes.isNotEmpty()) HulySearchField(query, { query = it }, Modifier.fillMaxWidth())
                if (labels.isNotEmpty()) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(chosen == null, { label = "" }, { Text("Semua") })
                        labels.forEach { FilterChip(chosen == it, { label = it }, { Text(it) }) }
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            item { EmptyState(if (notes.isEmpty()) "Belum ada catatan" else "Tidak ditemukan") }
        }
        items(shown, key = { it.id }) { note ->
            NoteRow(note) { onOpen(note.id) }
            HorizontalDivider(color = Huly.colors.border)
        }
    }
}

@Composable
private fun NoteRow(note: Note, onClick: () -> Unit) {
    val c = Huly.colors
    val preview = if (note.title.isBlank()) "" else note.body.trim()
    val details = listOfNotNull(
        "Disematkan".takeIf { note.pinned },
        note.label.takeIf { it.isNotBlank() },
        note.updatedAt.atZone(ZoneId.systemDefault()).format(noteDate),
    ).joinToString(" · ")
    Column(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Buka catatan", onClick = onClick).padding(vertical = 12.dp),
    ) {
        Text(
            note.heading, color = c.textPrimary, style = MaterialTheme.typography.titleMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (preview.isNotEmpty()) {
            Text(
                preview, color = c.textSecondary, style = MaterialTheme.typography.bodyMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(details, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
}
