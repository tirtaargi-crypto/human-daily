package com.huly.feature.islamic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huly.core.normalizeSearch
import com.huly.core.parseAyahReference
import com.huly.designsystem.EmptyState
import com.huly.designsystem.ErrorState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulySearchField
import com.huly.designsystem.HulyTabs
import com.huly.designsystem.Skeleton
import com.huly.domain.Surah

@Composable
private fun Entry(leading: String, title: String, detail: String, trailing: String = "", onClick: () -> Unit) {
    val c = Huly.colors
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.heightIn(min = 68.dp).padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(leading, Modifier.width(36.dp), color = c.accent, style = MaterialTheme.typography.titleSmall)
            Column(Modifier.weight(1f)) {
                Text(title, color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
                Text(
                    detail, color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Text(trailing, color = c.textPrimary, style = MaterialTheme.typography.titleLarge)
        }
        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = c.border)
    }
}

@Composable
fun QuranTab(viewModel: IslamicViewModel, onOpenAyah: (Int, Int) -> Unit) {
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val hits by viewModel.hits.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var view by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(query) { viewModel.search(query) }

    Column(Modifier.fillMaxSize()) {
        HulySearchField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 24.dp))
        HulyTabs(listOf("Surah", "Ditandai", "Riwayat"), view, { view = it }, Modifier.padding(horizontal = 24.dp, vertical = 12.dp))

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            when {
                view == 1 -> {
                    if (bookmarks.isEmpty()) item { EmptyState("Belum ada ayat ditandai") }
                    items(bookmarks, key = { "b${it.surah}:${it.ayah}" }) {
                        Entry("${it.surah}", it.surahName, "Ayat ${it.ayah}") { onOpenAyah(it.surah, it.ayah) }
                    }
                }
                view == 2 -> {
                    if (history.isEmpty()) item { EmptyState("Belum ada riwayat bacaan") }
                    items(history, key = { "h${it.surah}" }) {
                        Entry("${it.surah}", it.surahName, "Terakhir di ayat ${it.ayah}") { onOpenAyah(it.surah, it.ayah) }
                    }
                }
                else -> when (val state = surahs) {
                    Load.Loading -> items(8, key = { "s$it" }) {
                        Skeleton(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp))
                    }
                    is Load.Failed -> item { ErrorState(state.message, viewModel::loadSurahs) }
                    is Load.Ready -> {
                        val needle = normalizeSearch(query)
                        val reference = parseAyahReference(query)
                        val matches: List<Surah> = state.value.filter {
                            needle.isEmpty() || normalizeSearch(it.name).contains(needle) || "${it.number}" == needle
                        }
                        if (reference != null) {
                            val target = state.value.getOrNull(reference.first - 1)
                            if (target != null && reference.second <= target.ayahCount) {
                                item(key = "reference") {
                                    Entry("→", "${target.name} ayat ${reference.second}", "Buka ayat") {
                                        onOpenAyah(target.number, reference.second)
                                    }
                                }
                            }
                        }
                        items(matches, key = { it.number }) {
                            Entry("${it.number}", it.name, "${it.meaning} · ${it.ayahCount} ayat", it.arabic) {
                                onOpenAyah(it.number, 1)
                            }
                        }
                        items(hits, key = { "t${it.surah}:${it.ayah}" }) {
                            Entry("${it.surah}:${it.ayah}", it.surahName, it.snippet) { onOpenAyah(it.surah, it.ayah) }
                        }
                        if (matches.isEmpty() && hits.isEmpty() && reference == null) {
                            item { EmptyState("Tidak ditemukan", hint = "Isi terjemahan dicari pada surah yang sudah dibuka") }
                        }
                    }
                }
            }
        }
    }
}
