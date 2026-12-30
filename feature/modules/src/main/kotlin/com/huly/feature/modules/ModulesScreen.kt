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
import com.huly.core.AppModule
import com.huly.designsystem.EmptyState
import com.huly.designsystem.GroupDivider
import com.huly.designsystem.Huly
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
    hidden: Set<AppModule>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader("Modules")
        val shown = AppModule.entries.filter { it !in hidden }
        if (shown.isEmpty()) {
            EmptyState("Semua modul disembunyikan", hint = "Nyalakan lagi di Profile, bagian Modul")
        } else {
            SettingsGroup {
                shown.forEachIndexed { index, module ->
                    if (index > 0) GroupDivider()
                    val (icon, open) = when (module) {
                        AppModule.ISLAMIC -> R.drawable.ic_prayer to onIslamic
                        AppModule.FINANCE -> R.drawable.ic_wallet to onFinance
                        AppModule.HEALTH -> R.drawable.ic_health to onHealth
                        AppModule.PRODUCTIVITY -> R.drawable.ic_calendar to onProductivity
                        AppModule.LEARNING -> R.drawable.ic_book to onLearning
                        AppModule.GROWTH -> R.drawable.ic_growth to onGrowth
                    }
                    SettingsRow(icon, module.label, value = module.detail, onClick = open)
                }
            }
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
