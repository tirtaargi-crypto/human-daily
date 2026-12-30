package com.huly.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import com.huly.core.AppModule
import com.huly.core.DayValues
import com.huly.core.Period
import com.huly.core.average
import com.huly.core.formatRupiah
import com.huly.core.habitProgress
import com.huly.core.percentChange
import com.huly.core.total
import com.huly.core.trend
import com.huly.core.window
import com.huly.designsystem.BarChart
import com.huly.designsystem.EmptyState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyProgress
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader
import com.huly.designsystem.Skeleton
import java.time.LocalDate

private data class Metric(val label: String, val value: String, val detail: String = "", val progress: Float? = null)

private data class Series(val label: String, val values: DayValues)

private fun duration(minutes: Long): String =
    if (minutes < 60) "$minutes mnt" else "${minutes / 60} j ${minutes % 60} mnt"

/** How a count moved against the window before. Empty when both are zero. */
private fun change(now: Long, before: Long, format: (Long) -> String = { "$it" }): String = when {
    now == 0L && before == 0L -> ""
    now == before -> "Sama seperti periode sebelumnya"
    now > before -> "Naik ${format(now - before)} dari periode sebelumnya"
    else -> "Turun ${format(before - now)} dari periode sebelumnya"
}

/** A module's figures appear once it has a record, so an unused module does not show rows of zeros. */
private fun metrics(data: InsightsData, period: Period, today: LocalDate, hidden: Set<AppModule>): List<Metric> {
    val now = period.window(today)
    val before = period.window(today, 1)
    val list = mutableListOf<Metric>()

    fun count(label: String, values: DayValues, format: (Long) -> String = { "$it" }) {
        list += Metric(label, format(values.total(now)), change(values.total(now), values.total(before), format))
    }

    if (AppModule.PRODUCTIVITY !in hidden && data.tasksDone.isNotEmpty()) count("Tugas selesai", data.tasksDone)
    if (AppModule.GROWTH !in hidden && data.habits.isNotEmpty()) {
        val (done, planned) = habitProgress(data.habits, now, today)
        list += Metric(
            "Kebiasaan",
            if (planned == 0) "-" else "$done dari $planned",
            if (planned == 0) "Belum ada jadwal yang lewat" else "${done * 100 / planned}% sesuai jadwal",
            if (planned == 0) null else done.toFloat() / planned,
        )
    }
    if (AppModule.LEARNING !in hidden && data.focus.isNotEmpty()) count("Waktu fokus", data.focus, ::duration)
    if (AppModule.HEALTH !in hidden) {
        if (data.workouts.isNotEmpty()) {
            list += Metric(
                "Latihan", "${data.workouts.total(now)} sesi",
                "${duration(data.workoutMinutes.total(now))} dalam periode ini",
            )
        }
        if (data.water.isNotEmpty()) {
            list += Metric(
                "Air minum", data.water.average(now)?.let { "$it ml" } ?: "-", "Rata-rata pada hari yang dicatat",
            )
        }
        if (data.sleep.isNotEmpty()) {
            list += Metric(
                "Tidur", data.sleep.average(now)?.let(::duration) ?: "-", "Rata-rata pada malam yang dicatat",
            )
        }
    }
    if (AppModule.FINANCE !in hidden && (data.expense.isNotEmpty() || data.income.isNotEmpty())) {
        val spent = data.expense.total(now)
        val percent = percentChange(spent, data.expense.total(before))
        list += Metric(
            "Pengeluaran", formatRupiah(spent),
            when {
                percent == null -> ""
                percent > 0 -> "Naik $percent% dari periode sebelumnya"
                percent < 0 -> "Turun ${-percent}% dari periode sebelumnya"
                else -> "Sama seperti periode sebelumnya"
            },
        )
        list += Metric("Pemasukan", formatRupiah(data.income.total(now)))
    }
    if (AppModule.GROWTH !in hidden && data.journal.isNotEmpty()) {
        val inside = data.journal.filter { it.date in now }
        val mood = inside.mapNotNull { it.mood }.groupingBy { it }.eachCount()
            .maxWithOrNull(compareBy({ it.value }, { it.key }))?.key
        list += Metric(
            "Jurnal", "${inside.size} catatan",
            mood?.let { "Suasana paling sering: ${it.label.lowercase()}" }.orEmpty(),
        )
    }
    return list
}

private fun series(data: InsightsData, hidden: Set<AppModule>): List<Series> = listOfNotNull(
    Series("Tugas", data.tasksDone).takeIf { AppModule.PRODUCTIVITY !in hidden },
    Series("Kebiasaan", data.habitTicks).takeIf { AppModule.GROWTH !in hidden },
    Series("Fokus", data.focus).takeIf { AppModule.LEARNING !in hidden },
    Series("Latihan", data.workoutMinutes).takeIf { AppModule.HEALTH !in hidden },
    Series("Pengeluaran", data.expense).takeIf { AppModule.FINANCE !in hidden },
).filter { it.values.isNotEmpty() }

/** Records made per module in the window. */
private fun activity(data: InsightsData, period: Period, today: LocalDate, hidden: Set<AppModule>):
    List<Pair<AppModule, Long>> {
    val range = period.window(today)
    val journalDays = data.journal.count { it.date in range }.toLong()
    return listOf(
        AppModule.PRODUCTIVITY to data.tasksDone.total(range),
        AppModule.GROWTH to data.habitTicks.total(range) + journalDays,
        AppModule.LEARNING to data.focusSessions.total(range) + data.noteEdits.total(range),
        AppModule.HEALTH to data.workouts.total(range) +
            data.water.keys.count { it in range } + data.sleep.keys.count { it in range },
        AppModule.FINANCE to data.expense.keys.plus(data.income.keys).count { it in range }.toLong(),
    ).filter { it.first !in hidden && it.second > 0 }.sortedByDescending { it.second }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    hiddenModules: Set<AppModule>,
    modifier: Modifier = Modifier,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(1) }
    var chosen by rememberSaveable { mutableIntStateOf(0) }
    val period = Period.entries[tab]
    val today = LocalDate.now()
    val c = Huly.colors

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Insights")
        HulyTabs(Period.entries.map { it.label }, tab, { tab = it })
        if (data.loading) {
            repeat(5) { Skeleton(Modifier.fillMaxWidth()) }
            return@Column
        }
        if (data.failed) {
            EmptyState("Ringkasan gagal dibuka", hint = "Tutup lalu buka lagi aplikasinya")
            return@Column
        }
        if (data.empty) {
            EmptyState("Belum ada aktivitas", hint = "Ringkasan muncul setelah kamu mencatat sesuatu")
            return@Column
        }

        SectionHeader("Ringkasan")
        metrics(data, period, today, hiddenModules).forEach { metric ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        metric.label, Modifier.weight(1f),
                        color = c.textPrimary, style = MaterialTheme.typography.titleMedium,
                    )
                    Text(metric.value, color = c.textPrimary, style = MaterialTheme.typography.titleLarge)
                }
                if (metric.detail.isNotEmpty()) {
                    Text(metric.detail, color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
                metric.progress?.let { HulyProgress(it, "${metric.label} ${metric.value}") }
                HorizontalDivider(color = c.border)
            }
        }

        val trends = series(data, hiddenModules)
        if (trends.isNotEmpty()) {
            SectionHeader(if (period == Period.MONTH) "Tren, per 5 hari" else "Tren 7 hari")
            val index = chosen.coerceIn(0, trends.lastIndex)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                trends.forEachIndexed { i, item -> FilterChip(i == index, { chosen = i }, { Text(item.label) }) }
            }
            val bars = trends[index].values.trend(period, today)
            BarChart(
                bars.map { (day, value) -> "${day.dayOfMonth}" to value.toFloat() },
                "Tren ${trends[index].label}: " + bars.joinToString { "${it.first}: ${it.second}" },
            )
        }

        if (AppModule.FINANCE !in hiddenModules && data.goals.isNotEmpty()) {
            SectionHeader("Target tabungan")
            data.goals.forEach { goal ->
                val part = if (goal.target > 0) goal.saved.toFloat() / goal.target else 0f
                Text(goal.name, color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
                HulyProgress(part, "${goal.name}: ${(part * 100).toInt()} persen")
                Text(
                    "${formatRupiah(goal.saved)} dari ${formatRupiah(goal.target)}",
                    color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        val modules = activity(data, period, today, hiddenModules)
        if (modules.isNotEmpty()) {
            SectionHeader("Aktivitas per modul")
            val most = modules.first().second
            modules.forEach { (module, count) ->
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        module.label, Modifier.weight(1f),
                        color = c.textPrimary, style = MaterialTheme.typography.bodyLarge,
                    )
                    Text("$count catatan", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                HulyProgress(count.toFloat() / most, "${module.label}: $count catatan")
            }
        }
    }
}
