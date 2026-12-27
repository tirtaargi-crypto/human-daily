package com.huly.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.huly.designsystem.Huly
import com.huly.designsystem.HulySurface
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.HulyTheme
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader
import com.huly.domain.DesignStyle
import com.huly.domain.ThemeMode

/** A miniature drawn with the real depth system, so it shows exactly what will change. */
@Composable
private fun Preview(style: DesignStyle, dark: Boolean) {
    HulyTheme(style, dark) {
        val c = Huly.colors
        Column(
            Modifier.fillMaxWidth().background(c.background, RoundedCornerShape(14.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HulySurface(Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {}
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HulySurface(Modifier.weight(1f).height(32.dp), shape = RoundedCornerShape(10.dp), color = c.accent) {}
                HulySurface(Modifier.weight(1f).height(32.dp), shape = RoundedCornerShape(10.dp)) {}
            }
        }
    }
}

@Composable
fun AppearanceScreen(
    style: DesignStyle,
    mode: ThemeMode,
    onStyle: (DesignStyle) -> Unit,
    onMode: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Huly.colors
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader("Tampilan", onBack = onBack)
        SectionHeader("Gaya")
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DesignStyle.entries.forEach { option ->
                val active = option == style
                Box(
                    Modifier.weight(1f)
                        .border(2.dp, if (active) c.accent else c.border, RoundedCornerShape(18.dp))
                        .selectable(active, role = Role.RadioButton) { onStyle(option) }
                        .padding(6.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Preview(option, c.dark)
                        Text(
                            if (option == DesignStyle.CLAY) "Claymorphism" else "Neumorphism",
                            color = c.textPrimary, style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
        SectionHeader("Tema")
        HulyTabs(listOf("Terang", "Gelap", "Sistem"), mode.ordinal, { onMode(ThemeMode.entries[it]) })
    }
}
