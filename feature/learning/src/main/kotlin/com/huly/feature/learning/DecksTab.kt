package com.huly.feature.learning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.core.Deck
import com.huly.core.dueCards
import com.huly.designsystem.EmptyState
import com.huly.designsystem.GroupDivider
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.R
import com.huly.designsystem.SettingsGroup
import com.huly.designsystem.SettingsRow
import java.time.LocalDate

@Composable
internal fun DecksTab(decks: List<Deck>, onOpen: (Long) -> Unit, onAdd: (String) -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HulyButton("Buat dek", { adding = true }, Modifier.fillMaxWidth())
        if (decks.isEmpty()) {
            EmptyState("Belum ada dek", hint = "Dek berisi kartu tanya jawab untuk diulang berkala")
        } else {
            SettingsGroup {
                decks.forEachIndexed { index, deck ->
                    if (index > 0) GroupDivider()
                    val due = dueCards(deck.cards, today).size
                    SettingsRow(
                        R.drawable.ic_book, deck.name,
                        value = "${deck.cards.size} kartu" + if (due > 0) " · $due siap diulang" else "",
                        onClick = { onOpen(deck.id) },
                    )
                }
            }
        }
    }
    if (adding) NameDialog("Dek baru", "", { adding = false }, onAdd)
}

@Composable
internal fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { HulyTextField(name, { name = it.take(60) }, "Nama dek", Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton(
                {
                    onSave(name)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Batal") } },
    )
}
