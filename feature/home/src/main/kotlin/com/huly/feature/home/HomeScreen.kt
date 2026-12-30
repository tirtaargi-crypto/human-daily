package com.huly.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.huly.core.AppModule
import com.huly.core.BudgetLevel
import com.huly.core.Deck
import com.huly.core.FocusSession
import com.huly.core.Habit
import com.huly.core.HomeLayout
import com.huly.core.HomeSection
import com.huly.core.Prayer
import com.huly.core.Shortcut
import com.huly.core.Task
import com.huly.core.Transaction
import com.huly.core.WorkoutLog
import com.huly.core.agenda
import com.huly.core.budgetLevel
import com.huly.core.dueCards
import com.huly.core.formatRupiah
import com.huly.core.greetingFor
import com.huly.core.nextPrayer
import com.huly.core.overdue
import com.huly.core.summarize
import com.huly.core.weekOf
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Depth
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.HulySurface
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.R
import com.huly.designsystem.SectionHeader
import com.huly.designsystem.SettingsGroup
import com.huly.designsystem.SettingsRow
import com.huly.designsystem.Skeleton
import com.huly.domain.Budget
import com.huly.domain.IslamicSettings
import com.huly.domain.LastRead
import com.huly.domain.WaterDay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlinx.coroutines.delay

/** Rows shown per list before it points into the module. */
private const val PREVIEW = 4

/** Everything Home summarizes, straight from stored records. */
data class HomeUi(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val tasks: List<Task> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val journalDays: Set<LocalDate> = emptySet(),
    val decks: List<Deck> = emptyList(),
    val sessions: List<FocusSession> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val water: List<WaterDay> = emptyList(),
    val waterTarget: Int = 2000,
    val workouts: List<WorkoutLog> = emptyList(),
    /** A failed write from Home. */
    val message: String? = null,
)

class HomeActions(
    val customize: () -> Unit,
    val prayer: () -> Unit,
    val quran: () -> Unit,
    val continueReading: (LastRead) -> Unit,
    val shortcut: (Shortcut) -> Unit,
    val open: (AppModule) -> Unit,
    val taskDone: (Long, Boolean) -> Unit,
    val habitDone: (Long, Boolean) -> Unit,
    val addWater: () -> Unit,
)

@Composable
fun HomeScreen(
    name: String,
    islamic: IslamicSettings,
    lastRead: LastRead?,
    layout: HomeLayout,
    hiddenModules: Set<AppModule>,
    ui: HomeUi,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val owner = LocalLifecycleOwner.current
    val now by produceState(LocalDateTime.now(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDateTime.now()
                delay(30_000)
            }
        }
    }
    val today = now.toLocalDate()
    val c = Huly.colors
    val sections = layout.visible(hiddenModules)

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                Text(
                    now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", IndonesianLocale)),
                    color = c.textSecondary, style = MaterialTheme.typography.bodyMedium,
                )
                Text(greetingFor(now.hour), color = c.textPrimary, style = MaterialTheme.typography.headlineMedium)
                if (name.isNotBlank()) Text(name, color = c.accent, style = MaterialTheme.typography.headlineMedium)
            }
            TextButton(actions.customize) { Text("Atur") }
        }
        ui.message?.let { Text(it, color = c.error, style = MaterialTheme.typography.bodyMedium) }
        if (ui.failed) Text("Sebagian ringkasan gagal dibuka. Tutup lalu buka lagi aplikasinya.", color = c.error)
        if (sections.isEmpty()) EmptyState("Semua bagian disembunyikan", hint = "Tekan Atur untuk menampilkannya lagi")

        sections.forEach { section ->
            // Blocks built from records wait for them; the rest can draw at once.
            val needsRecords = section != HomeSection.WEEK && section != HomeSection.PRAYER &&
                section != HomeSection.SHORTCUTS && section != HomeSection.READING
            when {
                needsRecords && ui.failed -> Unit
                needsRecords && ui.loading -> Skeleton(Modifier.fillMaxWidth())
                else -> when (section) {
                    HomeSection.WEEK -> Week(today)
                    HomeSection.PRAYER -> PrayerBlock(now, islamic, actions.prayer)
                    HomeSection.AGENDA -> AgendaBlock(ui.tasks, today, actions)
                    HomeSection.HABITS -> HabitsBlock(ui, today, actions)
                    HomeSection.SHORTCUTS -> Shortcuts(layout.shownShortcuts(hiddenModules), actions.shortcut)
                    HomeSection.FINANCE -> FinanceBlock(ui, today) { actions.open(AppModule.FINANCE) }
                    HomeSection.HEALTH -> HealthBlock(ui, today, actions)
                    HomeSection.LEARNING -> LearningBlock(ui, today) { actions.open(AppModule.LEARNING) }
                    HomeSection.READING -> Reading(lastRead, actions)
                }
            }
        }
    }
}

@Composable
private fun Week(today: LocalDate) {
    val c = Huly.colors
    Row(Modifier.fillMaxWidth()) {
        weekOf(today).forEach { day ->
            val current = day == today
            Column(
                Modifier.weight(1f).heightIn(min = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    day.dayOfWeek.getDisplayName(TextStyle.SHORT, IndonesianLocale),
                    color = c.textSecondary, style = MaterialTheme.typography.labelSmall,
                )
                HulySurface(
                    depth = if (current) Depth.RAISED else Depth.FLAT,
                    shape = RoundedCornerShape(10.dp),
                    color = if (current) c.accent else c.background,
                ) {
                    Text(
                        day.dayOfMonth.toString(),
                        Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        color = if (current) c.onAccent else c.textPrimary,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerBlock(now: LocalDateTime, islamic: IslamicSettings, onOpen: () -> Unit) {
    val c = Huly.colors
    val place = islamic.place
    if (place == null) {
        SettingsGroup { SettingsRow(R.drawable.ic_prayer, "Atur lokasi salat", onClick = onOpen) }
        return
    }
    val zone = place.zone?.let { ZoneId.of(it) } ?: ZoneId.systemDefault()
    val next = nextPrayer(
        now.atZone(ZoneId.systemDefault()).withZoneSameInstant(zone),
        place.latitude, place.longitude, islamic.method, islamic.hanafi,
        Prayer.entries.filter { it.obligatory }.toSet(),
    ) ?: return
    HulySurface(Modifier.fillMaxWidth(), color = c.accentSoft) {
        Row(
            Modifier.clickable(onClickLabel = "Jadwal dan kiblat", onClick = onOpen).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Salat berikutnya", color = c.textSecondary, style = MaterialTheme.typography.labelMedium)
                Text(next.prayer.label, color = c.textPrimary, style = MaterialTheme.typography.titleLarge)
                Text(place.name, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                next.time.format(DateTimeFormatter.ofPattern("HH:mm")),
                color = c.textPrimary, style = MaterialTheme.typography.displaySmall,
            )
        }
    }
}

/** A block title that opens its module. */
@Composable
private fun Title(text: String, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SectionHeader(text, Modifier.weight(1f))
        TextButton(onOpen, Modifier.semantics { contentDescription = "Buka $text" }) { Text("Buka") }
    }
}

@Composable
private fun CheckRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Huly.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onChange, Modifier.semantics { contentDescription = "Selesai: $title" })
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(
                title,
                color = if (checked) c.textSecondary else c.textPrimary,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (checked) TextDecoration.LineThrough else null,
            )
            if (detail.isNotEmpty()) Text(detail, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Line(text: String) {
    Text(text, color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun AgendaBlock(tasks: List<Task>, today: LocalDate, actions: HomeActions) {
    val open = { actions.open(AppModule.PRODUCTIVITY) }
    val items = agenda(tasks, today)
    val late = overdue(tasks, today)
    Column {
        Title("Tugas hari ini", open)
        if (late.isNotEmpty()) {
            Text(
                "${late.size} tugas terlewat",
                Modifier.fillMaxWidth().clickable(onClickLabel = "Lihat", onClick = open).padding(vertical = 8.dp),
                color = Huly.colors.warning, style = MaterialTheme.typography.titleSmall,
            )
        }
        if (items.isEmpty()) Line("Tidak ada tugas untuk hari ini")
        items.take(PREVIEW).forEach { item ->
            val time = item.task.time?.let { "%02d.%02d".format(it / 60, it % 60) }.orEmpty()
            CheckRow(item.task.title, time, item.done) { actions.taskDone(item.task.id, it) }
        }
        if (items.size > PREVIEW) Line("${items.size - PREVIEW} tugas lagi")
    }
}

@Composable
private fun HabitsBlock(ui: HomeUi, today: LocalDate, actions: HomeActions) {
    val due = ui.habits.filter { it.scheduledOn(today) }
    val done = due.count { today in it.checks }
    Column {
        Title("Kebiasaan hari ini") { actions.open(AppModule.GROWTH) }
        when {
            ui.habits.isEmpty() -> Line("Belum ada kebiasaan")
            due.isEmpty() -> Line("Tidak ada jadwal kebiasaan hari ini")
            else -> {
                Line("$done dari ${due.size} selesai")
                HulyProgress(done.toFloat() / due.size, "$done dari ${due.size} kebiasaan selesai")
                // Open ones first, so what is left to do is always in view.
                due.sortedBy { today in it.checks }.take(PREVIEW).forEach { habit ->
                    CheckRow(habit.name, "", today in habit.checks) { actions.habitDone(habit.id, it) }
                }
                if (due.size > PREVIEW) Line("${due.size - PREVIEW} kebiasaan lagi")
            }
        }
        if (today !in ui.journalDays) Line("Jurnal hari ini belum ditulis")
    }
}

@Composable
private fun Shortcuts(shortcuts: List<Shortcut>, onClick: (Shortcut) -> Unit) {
    if (shortcuts.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shortcuts.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { shortcut ->
                    HulyButton(shortcut.label, { onClick(shortcut) }, Modifier.weight(1f), kind = ButtonKind.SECONDARY)
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FinanceBlock(ui: HomeUi, today: LocalDate, onOpen: () -> Unit) {
    val c = Huly.colors
    val month = summarize(ui.transactions, YearMonth.from(today))
    val spent = month.expenseByCategory.associate { it.category to it.amount }
    Column {
        Title("Keuangan bulan ini", onOpen)
        if (month.income == 0L && month.expense == 0L) {
            Line("Belum ada transaksi bulan ini")
        } else {
            Text(formatRupiah(month.expense), color = c.textPrimary, style = MaterialTheme.typography.displaySmall)
            Line("Pengeluaran. Pemasukan ${formatRupiah(month.income)}")
        }
        ui.budgets.forEach { budget ->
            val used = spent[budget.category] ?: 0L
            val level = budgetLevel(used, budget.limit)
            if (level != BudgetLevel.OK) {
                Text(
                    "Anggaran ${budget.category} " +
                        if (level == BudgetLevel.OVER) "terlewati" else "hampir habis",
                    color = if (level == BudgetLevel.OVER) c.error else c.warning,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun HealthBlock(ui: HomeUi, today: LocalDate, actions: HomeActions) {
    val water = ui.water.firstOrNull { it.date == today }?.ml ?: 0
    val minutes = ui.workouts.filter { it.date == today }.sumOf { it.minutes }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Title("Air minum dan latihan") { actions.open(AppModule.HEALTH) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "$water dari ${ui.waterTarget} ml",
                    color = Huly.colors.textPrimary, style = MaterialTheme.typography.titleMedium,
                )
                HulyProgress(water.toFloat() / ui.waterTarget.coerceAtLeast(1), "Air minum hari ini")
            }
            Spacer(Modifier.width(12.dp))
            HulyButton("+250 ml", actions.addWater, kind = ButtonKind.SECONDARY)
        }
        Line(if (minutes > 0) "Sudah latihan $minutes menit hari ini" else "Belum latihan hari ini")
    }
}

@Composable
private fun LearningBlock(ui: HomeUi, today: LocalDate, onOpen: () -> Unit) {
    val focus = ui.sessions.filter { it.date == today }.sumOf { it.minutes }
    val due = ui.decks.sumOf { dueCards(it.cards, today).size }
    Column {
        Title("Fokus dan flashcard", onOpen)
        Line(if (focus > 0) "Sudah fokus $focus menit hari ini" else "Belum ada sesi fokus hari ini")
        Line(if (due > 0) "$due kartu siap diulang" else "Tidak ada kartu yang perlu diulang")
    }
}

@Composable
private fun Reading(lastRead: LastRead?, actions: HomeActions) {
    SettingsGroup {
        if (lastRead != null) {
            SettingsRow(
                R.drawable.ic_book, lastRead.surahName, value = "Lanjutkan ayat ${lastRead.ayah}",
                onClick = { actions.continueReading(lastRead) },
            )
        } else {
            SettingsRow(R.drawable.ic_book, "Mulai membaca Al-Qur'an", onClick = actions.quran)
        }
    }
}
