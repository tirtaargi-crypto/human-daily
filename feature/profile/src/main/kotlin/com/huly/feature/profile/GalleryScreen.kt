package com.huly.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.designsystem.*
import com.huly.designsystem.R
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch

/** Debug-only: exercises every shared component in all four theme combinations. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var text by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var on by rememberSaveable { mutableStateOf(true) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var level by rememberSaveable { mutableFloatStateOf(.4f) }
    var playing by rememberSaveable { mutableStateOf(false) }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var dialog by rememberSaveable { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableStateOf(false) }
    var picker by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HulyIconButton(R.drawable.ic_back, "Kembali", onBack)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HulyButton("Primary", { scope.launch { snackbar.showSnackbar("Tersimpan") } })
                HulyButton("Secondary", { dialog = true }, kind = ButtonKind.SECONDARY)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HulyButton("Disabled", {}, enabled = false)
                HulyButton("Loading", {}, loading = true)
            }
            HulyTextField(text, { text = it }, "Text field", Modifier.fillMaxWidth(), error = if (text.length > 10) "Maksimal 10 karakter" else null)
            HulySearchField(query, { query = it }, Modifier.fillMaxWidth())
            HulyTabs(listOf("Satu", "Dua", "Tiga"), tab, { tab = it })
            HulySwitch("Switch", on, { on = it })
            HulyCheckbox("Checkbox", on, { on = it })
            HulyRadio("Radio", on, { on = true })
            HulyDropdown(listOf("Satu", "Dua", "Tiga"), tab, { tab = it })
            AudioPlayerBar("Audio player", playing, level, { playing = !playing }, { level = it })
            HulyProgress(level, "Progres contoh")
            BarChart(listOf("A" to 3f, "B" to 7f, "C" to 5f), "Grafik contoh: 3, 7, 5")
            MonthCalendar(YearMonth.now(), date, { date = it })
            HulyButton("Date picker", { picker = true }, kind = ButtonKind.SECONDARY)
            HulyButton("Bottom sheet", { sheet = true }, kind = ButtonKind.SECONDARY)
            Skeleton(Modifier.fillMaxWidth())
            EmptyState("Empty state")
            ErrorState("Gagal memuat", { scope.launch { snackbar.showSnackbar("Mencoba lagi") } })
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (dialog) {
        AlertDialog(
            onDismissRequest = { dialog = false },
            title = { Text("Dialog") },
            confirmButton = { TextButton({ dialog = false }) { Text("Tutup") } },
        )
    }
    if (picker) {
        DatePickerDialog(
            onDismissRequest = { picker = false },
            confirmButton = { TextButton({ picker = false }) { Text("Pilih") } },
        ) { DatePicker(rememberDatePickerState()) }
    }
    if (sheet) {
        ModalBottomSheet(onDismissRequest = { sheet = false }) {
            EmptyState("Bottom sheet")
        }
    }
}
