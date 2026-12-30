package com.huly.feature.growth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huly.core.JournalEntry
import com.huly.core.Mood
import com.huly.core.summarize
import com.huly.designsystem.BarChart
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.MonthCalendar
import com.huly.designsystem.SectionHeader
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun JournalTab(journal: List<JournalEntry>, onOpen: (Long) -> Unit) {
    val today = LocalDate.now()
    /** Months since year zero. */
    var shown by rememberSaveable { mutableLongStateOf(today.year * 12L + today.monthValue - 1) }
    val month = YearMonth.of((shown / 12).toInt(), (shown % 12).toInt() + 1)
    val inMonth = journal.filter { YearMonth.from(it.date) == month }
    val summary = summarize(journal, month)
    val c = Huly.colors

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HulyButton(
            if (journal.any { it.date == today }) "Ubah jurnal hari ini" else "Tulis jurnal hari ini",
            { onOpen(today.toEpochDay()) }, Modifier.fillMaxWidth(),
        )
        MonthArrows({ shown-- }, { shown++ }, canGoForward = month.isBefore(YearMonth.from(today)))
        MonthCalendar(
            month, selected = null, onSelect = { if (!it.isAfter(today)) onOpen(it.toEpochDay()) },
            marked = inMonth.map { it.date }.toSet(),
        )
        SectionHeader("Ringkasan bulan ini")
        if (summary.entries == 0) {
            EmptyState("Belum ada catatan", hint = "Ketuk tanggal di kalender untuk menulis")
        } else {
            val common = summary.common?.let { ", paling sering ${it.label.lowercase()}" }.orEmpty()
            Text(
                "${summary.entries} catatan$common",
                color = c.textPrimary, style = MaterialTheme.typography.bodyLarge,
            )
            if (summary.moods.isNotEmpty()) {
                BarChart(
                    Mood.entries.map { it.label to (summary.moods[it] ?: 0).toFloat() },
                    "Suasana hati: " + Mood.entries.joinToString { "${it.label} ${summary.moods[it] ?: 0}" },
                )
            }
            inMonth.sortedByDescending { it.date }.forEach { entry ->
                Column(
                    Modifier.fillMaxWidth().clickable(onClickLabel = "Buka") { onOpen(entry.date.toEpochDay()) }
                        .padding(vertical = 8.dp),
                ) {
                    Text(dayName(entry.date), color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
                    val detail = listOfNotNull(entry.mood?.label, entry.preview.ifEmpty { null }).joinToString(" · ")
                    Text(
                        detail, color = c.textSecondary, style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(color = c.border)
            }
        }
    }
}
