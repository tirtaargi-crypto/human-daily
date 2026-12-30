package com.huly.feature.modules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.designsystem.Huly
import com.huly.designsystem.GroupDivider
import com.huly.designsystem.HulyListItem
import com.huly.designsystem.R
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader
import com.huly.designsystem.SettingsGroup
import com.huly.designsystem.SettingsRow

/** A module moves up to the group once its phase is implemented. */
private val upcoming = listOf("Utilitas")

@Composable
fun ModulesScreen(
    onIslamic: () -> Unit,
    onFinance: () -> Unit,
    onHealth: () -> Unit,
    onProductivity: () -> Unit,
    onLearning: () -> Unit,
    onGrowth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader("Modules")
        SettingsGroup {
            SettingsRow(R.drawable.ic_prayer, "Islamic Center", value = "Quran, salat, doa", onClick = onIslamic)
            GroupDivider()
            SettingsRow(R.drawable.ic_wallet, "Keuangan", value = "Transaksi, anggaran, tabungan", onClick = onFinance)
            GroupDivider()
            SettingsRow(R.drawable.ic_health, "Kesehatan", value = "Latihan, air minum, tidur", onClick = onHealth)
            GroupDivider()
            SettingsRow(
                R.drawable.ic_calendar, "Produktivitas", value = "Kalender, tugas, pengingat", onClick = onProductivity,
            )
            GroupDivider()
            SettingsRow(R.drawable.ic_book, "Belajar", value = "Catatan, flashcard, fokus", onClick = onLearning)
            GroupDivider()
            SettingsRow(R.drawable.ic_growth, "Pengembangan Diri", value = "Kebiasaan, jurnal", onClick = onGrowth)
        }
        SectionHeader("Segera")
        Column {
            upcoming.forEach { name ->
                HulyListItem(name)
                HorizontalDivider(color = Huly.colors.border)
            }
        }
    }
}
