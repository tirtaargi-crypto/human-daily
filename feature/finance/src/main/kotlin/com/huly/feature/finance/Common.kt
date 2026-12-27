package com.huly.feature.finance

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyIconButton
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.R
import java.time.YearMonth
import java.time.format.DateTimeFormatter

internal fun monthName(month: YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", IndonesianLocale))

@Composable
internal fun PeriodSwitcher(label: String, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HulyIconButton(R.drawable.ic_chevron_left, "Periode sebelumnya", onPrevious)
        Text(
            label, Modifier.weight(1f), color = Huly.colors.textPrimary,
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        HulyIconButton(R.drawable.ic_chevron, "Periode berikutnya", onNext)
    }
}
