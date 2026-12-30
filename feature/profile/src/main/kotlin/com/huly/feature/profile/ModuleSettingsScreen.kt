package com.huly.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huly.core.AppModule
import com.huly.designsystem.Huly
import com.huly.designsystem.HulySwitch
import com.huly.designsystem.ScreenHeader

@Composable
fun ModuleSettingsScreen(
    hidden: Set<AppModule>,
    onShown: (AppModule, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Modul", onBack = onBack)
        Text(
            "Modul yang dimatikan hilang dari Modules, Home, dan Insights. Datanya tetap tersimpan.",
            color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodyMedium,
        )
        AppModule.entries.forEach { module ->
            HulySwitch(module.label, module !in hidden, { onShown(module, it) })
        }
    }
}
