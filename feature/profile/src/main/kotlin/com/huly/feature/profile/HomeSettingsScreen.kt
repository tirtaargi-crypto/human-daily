package com.huly.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.huly.core.AppModule
import com.huly.core.HomeLayout
import com.huly.core.HomeSection
import com.huly.core.MAX_SHORTCUTS
import com.huly.core.Shortcut
import com.huly.designsystem.Huly
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader

/** Which blocks Home shows, in what order, and which shortcuts it offers. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeSettingsScreen(
    layout: HomeLayout,
    hiddenModules: Set<AppModule>,
    onShown: (HomeSection, Boolean) -> Unit,
    onMove: (HomeSection, Int) -> Unit,
    onShortcut: (Shortcut) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Huly.colors
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScreenHeader("Susunan Home", onBack = onBack)
        SectionHeader("Bagian dan urutan")
        layout.order.forEachIndexed { index, section ->
            val moduleHidden = section.module != null && section.module in hiddenModules
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(section.label, color = c.textPrimary, style = MaterialTheme.typography.bodyLarge)
                    if (moduleHidden) {
                        Text("Modulnya disembunyikan", color = c.textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                TextButton(
                    { onMove(section, -1) },
                    Modifier.semantics { contentDescription = "Naikkan ${section.label}" },
                    enabled = index > 0,
                ) { Text("↑", style = MaterialTheme.typography.titleLarge) }
                TextButton(
                    { onMove(section, 1) },
                    Modifier.semantics { contentDescription = "Turunkan ${section.label}" },
                    enabled = index < layout.order.lastIndex,
                ) { Text("↓", style = MaterialTheme.typography.titleLarge) }
                Switch(
                    section !in layout.hidden, { onShown(section, it) },
                    Modifier.semantics { contentDescription = "Tampilkan ${section.label}" },
                    enabled = !moduleHidden,
                )
            }
            HorizontalDivider(color = c.border)
        }
        SectionHeader("Pintasan, paling banyak $MAX_SHORTCUTS")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Shortcut.entries.filter { it.module !in hiddenModules }.forEach { shortcut ->
                val selected = shortcut in layout.shortcuts
                FilterChip(
                    selected, { onShortcut(shortcut) }, { Text(shortcut.label) },
                    enabled = selected || layout.shortcuts.size < MAX_SHORTCUTS,
                )
            }
        }
        TextButton(onReset) { Text("Kembalikan ke awal") }
    }
}
