package com.huly.feature.islamic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.huly.designsystem.AudioPlayerBar
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.ErrorState
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulyDropdown
import com.huly.designsystem.HulyIconButton
import com.huly.designsystem.HulySwitch
import com.huly.designsystem.R
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.Skeleton
import com.huly.domain.Ayah
import com.huly.domain.DownloadState
import com.huly.domain.IslamicSettings
import com.huly.domain.SurahContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Reciter name as it appears in the audio URL, so no name list has to be maintained. */
private fun reciterName(url: String) = url.substringBeforeLast('/').substringAfterLast('/').replace('-', ' ')

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: ReaderViewModel = hiltViewModel()) {
    val content by viewModel.content.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarked by viewModel.bookmarked.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    val tafsir by viewModel.tafsir.collectAsStateWithLifecycle()
    val download by viewModel.download.collectAsStateWithLifecycle()
    var tafsirAyah by rememberSaveable { mutableIntStateOf(0) }
    var options by rememberSaveable { mutableStateOf(false) }
    val surah = (content as? Load.Ready)?.value?.surah

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            title = surah?.name ?: "Al-Qur'an",
            subtitle = surah?.let { "${it.meaning} · ${it.ayahCount} ayat" },
            onBack = onBack,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            HulyIconButton(R.drawable.ic_tune, "Pengaturan bacaan", { options = true }, enabled = surah != null)
        }

        when (val state = content) {
            Load.Loading -> Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                repeat(6) { Skeleton(Modifier.fillMaxWidth()) }
            }
            is Load.Failed -> ErrorState(state.message, viewModel::load)
            is Load.Ready -> {
                val listState = rememberLazyListState()
                var positioned by rememberSaveable { mutableStateOf(false) }
                val activeAyah = if (player.surah == state.value.surah.number) player.ayah else 0

                LaunchedEffect(Unit) {
                    if (!positioned) {
                        listState.scrollToItem((viewModel.startAyah - 1).coerceAtLeast(0))
                        positioned = true
                    }
                    snapshotFlow { listState.firstVisibleItemIndex }.collectLatest { index ->
                        delay(800)
                        viewModel.markRead(index + 1)
                    }
                }
                LaunchedEffect(activeAyah) {
                    if (activeAyah > 0 && player.playing) listState.animateScrollToItem(activeAyah - 1)
                }

                LazyColumn(
                    Modifier.weight(1f),
                    state = listState,
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(state.value.ayat, key = { it.number }) { ayah ->
                        AyahRow(
                            ayah = ayah,
                            settings = settings,
                            active = ayah.number == activeAyah,
                            bookmarked = ayah.number in bookmarked,
                            onPlay = { viewModel.play(ayah.number) },
                            onBookmark = { viewModel.toggleBookmark(ayah.number) },
                            onTafsir = {
                                tafsirAyah = ayah.number
                                viewModel.loadTafsir()
                            },
                        )
                    }
                    item(key = "source") {
                        Text(
                            "Teks, terjemahan, tafsir: Kementerian Agama RI melalui EQuran.id. Audio: EveryAyah.",
                            Modifier.padding(24.dp),
                            color = Huly.colors.textSecondary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                if (activeAyah > 0) {
                    AudioPlayerBar(
                        title = if (player.failed) "Audio gagal dimuat" else "Ayat $activeAyah",
                        playing = player.playing,
                        position = player.position,
                        onToggle = viewModel::toggle,
                        onSeek = viewModel::seek,
                        modifier = Modifier.navigationBarsPadding().padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(viewModel::previous) {
                                Icon(painterResource(R.drawable.ic_previous), "Ayat sebelumnya", Modifier.size(20.dp))
                            }
                            IconButton(viewModel::next) {
                                Icon(painterResource(R.drawable.ic_next), "Ayat berikutnya", Modifier.size(20.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(viewModel::cycleRepeat) {
                                Text(
                                    when (player.repeat) {
                                        Player.REPEAT_MODE_ONE -> "Ulang ayat"
                                        Player.REPEAT_MODE_ALL -> "Ulang surah"
                                        else -> "Tanpa ulang"
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (tafsirAyah > 0) {
        ModalBottomSheet(onDismissRequest = { tafsirAyah = 0 }) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Tafsir ayat $tafsirAyah", style = MaterialTheme.typography.titleLarge)
                when (val state = tafsir) {
                    Load.Loading -> repeat(4) { Skeleton(Modifier.fillMaxWidth()) }
                    is Load.Failed -> ErrorState(state.message, viewModel::loadTafsir)
                    is Load.Ready -> Text(
                        state.value[tafsirAyah] ?: "Tafsir tidak tersedia",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }

    val ready = (content as? Load.Ready)?.value
    if (options && ready != null) {
        ModalBottomSheet(onDismissRequest = { options = false }) {
            ReadingOptions(ready, settings, download, viewModel)
        }
    }
}

@Composable
private fun ReadingOptions(
    content: SurahContent,
    settings: IslamicSettings,
    download: DownloadState,
    viewModel: ReaderViewModel,
) {
    val reciters = content.ayat.firstOrNull()?.audio.orEmpty().toSortedMap().toList()
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (reciters.isNotEmpty()) {
            Text("Qari", style = MaterialTheme.typography.titleSmall)
            HulyDropdown(
                options = reciters.map { reciterName(it.second) },
                selected = reciters.indexOfFirst { it.first == settings.qari }.coerceAtLeast(0),
                onSelect = { index -> viewModel.update { it.copy(qari = reciters[index].first) } },
            )
        }
        Text("Ukuran teks Arab", style = MaterialTheme.typography.titleSmall)
        Slider(
            value = settings.arabicSize,
            onValueChange = { size -> viewModel.update { it.copy(arabicSize = size) } },
            valueRange = 22f..44f,
            modifier = Modifier.semantics { contentDescription = "Ukuran teks Arab" },
        )
        HulySwitch("Teks latin", settings.showLatin, { on -> viewModel.update { it.copy(showLatin = on) } })
        HulySwitch("Terjemahan", settings.showTranslation, { on -> viewModel.update { it.copy(showTranslation = on) } })
        val downloaded = content.ayat.all {
            viewModel.isDownloaded(content.surah.number, settings.qari, it.number)
        }
        when {
            download is DownloadState.Running -> Text("Mengunduh ${download.done}/${content.ayat.size}")
            downloaded -> Text("Audio surah ini tersedia offline")
            else -> {
                if (download == DownloadState.Failed) Text("Unduhan gagal", color = Huly.colors.error)
                HulyButton("Unduh audio surah", viewModel::downloadAudio, kind = ButtonKind.SECONDARY)
            }
        }
    }
}

@Composable
private fun AyahRow(
    ayah: Ayah,
    settings: IslamicSettings,
    active: Boolean,
    bookmarked: Boolean,
    onPlay: () -> Unit,
    onBookmark: () -> Unit,
    onTafsir: () -> Unit,
) {
    val c = Huly.colors
    Column(
        Modifier.fillMaxWidth()
            .background(if (active) c.accentSoft else c.background)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${ayah.number}", color = c.accent, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            IconButton(onPlay) {
                Icon(painterResource(R.drawable.ic_play), "Putar ayat ${ayah.number}", Modifier.size(20.dp), tint = c.textSecondary)
            }
            IconButton(onBookmark) {
                Icon(
                    painterResource(if (bookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark),
                    if (bookmarked) "Hapus tanda" else "Tandai ayat",
                    Modifier.size(20.dp),
                    tint = if (bookmarked) c.accent else c.textSecondary,
                )
            }
            IconButton(onTafsir) {
                Icon(painterResource(R.drawable.ic_book), "Tafsir ayat ${ayah.number}", Modifier.size(20.dp), tint = c.textSecondary)
            }
        }
        Text(
            ayah.arabic,
            Modifier.fillMaxWidth(),
            color = c.textPrimary,
            style = TextStyle(
                fontSize = settings.arabicSize.sp,
                lineHeight = (settings.arabicSize * 2).sp,
                textAlign = TextAlign.Right,
                textDirection = TextDirection.Rtl,
            ),
        )
        if (settings.showLatin) Text(ayah.latin, color = c.accent, style = MaterialTheme.typography.bodyMedium)
        if (settings.showTranslation) Text(ayah.translation, color = c.textPrimary, style = MaterialTheme.typography.bodyLarge)
        HorizontalDivider(Modifier.padding(top = 4.dp), color = c.border)
    }
}
