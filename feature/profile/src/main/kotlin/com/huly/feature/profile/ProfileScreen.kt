package com.huly.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyListItem
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.SectionHeader
import com.huly.domain.DesignStyle
import com.huly.domain.ThemeMode
import com.huly.domain.UserPreferences

@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    onStyle: (DesignStyle) -> Unit,
    onMode: (ThemeMode) -> Unit,
    onName: (String) -> Unit,
    onAbout: () -> Unit,
    onGallery: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable(preferences.name) { mutableStateOf(preferences.name) }
    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Profile", Modifier.semantics { heading() },
            color = Huly.colors.textPrimary, style = MaterialTheme.typography.headlineMedium,
        )

        SectionHeader("Tampilan")
        HulyTabs(listOf("Clay", "Neumorph"), preferences.style.ordinal, { onStyle(DesignStyle.entries[it]) })
        HulyTabs(listOf("Terang", "Gelap", "Sistem"), preferences.mode.ordinal, { onMode(ThemeMode.entries[it]) })

        SectionHeader("Akun")
        HulyTextField(name, { name = it.take(40) }, "Nama", Modifier.fillMaxWidth())
        HulyButton("Simpan", { onName(name) }, enabled = name.trim() != preferences.name, kind = ButtonKind.PRIMARY)

        SectionHeader("Lainnya")
        HulyListItem("Tentang HULY", trailing = "›", onClick = onAbout)
        if (onGallery != null) HulyListItem("Komponen (debug)", trailing = "›", onClick = onGallery)
    }
}
