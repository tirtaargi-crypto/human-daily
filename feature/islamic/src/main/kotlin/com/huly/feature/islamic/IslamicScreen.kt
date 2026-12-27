package com.huly.feature.islamic

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.ScreenHeader

@Composable
fun IslamicScreen(
    initialTab: Int,
    onBack: () -> Unit,
    onOpenAyah: (surah: Int, ayah: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IslamicViewModel = hiltViewModel(),
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    Column(modifier.fillMaxSize()) {
        ScreenHeader("Islamic Center", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), onBack = onBack)
        HulyTabs(listOf("Quran", "Salat", "Koleksi"), tab, { tab = it }, Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        when (tab) {
            0 -> QuranTab(viewModel, onOpenAyah)
            1 -> PrayerTab(viewModel)
            else -> CollectionsTab(viewModel)
        }
    }
}
