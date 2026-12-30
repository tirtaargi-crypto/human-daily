package com.huly.feature.growth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.designsystem.HulyIconButton
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private val dayFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", IndonesianLocale)

internal fun dayName(date: LocalDate): String = date.format(dayFormat)

internal fun shortDay(day: DayOfWeek): String = day.getDisplayName(TextStyle.SHORT, IndonesianLocale)

internal fun daysText(days: Set<DayOfWeek>): String =
    if (days.size == 7) "Setiap hari" else days.sorted().joinToString { shortDay(it) }

/** Previous and next month, beside a month calendar. Later months than [canGoForward] allows are empty. */
@Composable
internal fun MonthArrows(onPrevious: () -> Unit, onNext: () -> Unit, canGoForward: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HulyIconButton(R.drawable.ic_chevron_left, "Bulan sebelumnya", onPrevious)
        HulyIconButton(R.drawable.ic_chevron, "Bulan berikutnya", onNext, enabled = canGoForward)
    }
}
