package com.huly.feature.islamic

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.huly.core.normalizeSearch
import com.huly.domain.AudioDownloader
import com.huly.domain.Bookmark
import com.huly.domain.Doa
import com.huly.domain.DownloadState
import com.huly.domain.IslamicSettings
import com.huly.domain.IslamicSettingsRepository
import com.huly.domain.LastRead
import com.huly.domain.QuranRepository
import com.huly.domain.SearchHit
import com.huly.domain.Surah
import com.huly.domain.SurahContent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Failed(val message: String) : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
}

private suspend fun <T> attempt(block: suspend () -> T): Load<T> = try {
    Load.Ready(block())
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    Load.Failed("Tidak ada koneksi internet")
} catch (e: Exception) {
    Load.Failed("Data gagal dimuat")
}

@HiltViewModel
class IslamicViewModel @Inject constructor(
    private val repository: QuranRepository,
    private val settingsRepository: IslamicSettingsRepository,
) : ViewModel() {
    val settings = settingsRepository.settings
    val bookmarks: StateFlow<List<Bookmark>> =
        repository.bookmarks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val history: StateFlow<List<LastRead>> =
        repository.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _surahs = MutableStateFlow<Load<List<Surah>>>(Load.Loading)
    val surahs = _surahs.asStateFlow()
    private val _doa = MutableStateFlow<Load<List<Doa>>>(Load.Loading)
    val doa = _doa.asStateFlow()
    private val _hits = MutableStateFlow<List<SearchHit>>(emptyList())
    val hits = _hits.asStateFlow()
    private var searchJob: Job? = null

    init {
        loadSurahs()
    }

    fun loadSurahs() {
        viewModelScope.launch {
            _surahs.value = Load.Loading
            _surahs.value = attempt { repository.surahs() }
        }
    }

    fun loadDoa() {
        if (_doa.value is Load.Ready) return
        viewModelScope.launch {
            _doa.value = Load.Loading
            _doa.value = attempt { repository.doa() }
        }
    }

    fun search(query: String) {
        searchJob?.cancel()
        if (normalizeSearch(query).length < 3) {
            _hits.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            _hits.value = repository.searchTranslations(query.trim())
        }
    }

    fun update(transform: (IslamicSettings) -> IslamicSettings) = settingsRepository.update(transform)
}

data class PlayerState(
    val surah: Int = 0,
    val ayah: Int = 0,
    val playing: Boolean = false,
    val position: Float = 0f,
    val repeat: Int = Player.REPEAT_MODE_OFF,
    val failed: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReaderViewModel @Inject constructor(
    saved: SavedStateHandle,
    private val repository: QuranRepository,
    private val settingsRepository: IslamicSettingsRepository,
    private val downloader: AudioDownloader,
    @ApplicationContext context: Context,
) : ViewModel() {
    private val number: Int = saved.get<Int>("number") ?: 1
    val startAyah: Int = saved.get<Int>("ayah") ?: 1

    val settings = settingsRepository.settings
    val bookmarked: StateFlow<Set<Int>> = repository.bookmarks
        .map { list -> list.filter { it.surah == number }.map { it.ayah }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val download: StateFlow<DownloadState> = settings.map { it.qari }
        .flatMapLatest { downloader.state(number, it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DownloadState.Idle)

    private val _content = MutableStateFlow<Load<SurahContent>>(Load.Loading)
    val content = _content.asStateFlow()
    private val _tafsir = MutableStateFlow<Load<Map<Int, String>>>(Load.Loading)
    val tafsir = _tafsir.asStateFlow()
    private val _player = MutableStateFlow(PlayerState())
    val player = _player.asStateFlow()

    private val controllerFuture = MediaController.Builder(
        context,
        SessionToken(context, ComponentName(context, QuranPlaybackService::class.java)),
    ).buildAsync()

    private val controller: MediaController?
        get() = if (controllerFuture.isDone) runCatching { controllerFuture.get() }.getOrNull() else null

    init {
        load()
        viewModelScope.launch {
            while (true) {
                refreshPlayer()
                delay(400)
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _content.value = Load.Loading
            _content.value = attempt { repository.surah(number) }
        }
    }

    fun loadTafsir() {
        if (_tafsir.value is Load.Ready) return
        viewModelScope.launch {
            _tafsir.value = Load.Loading
            _tafsir.value = attempt { repository.tafsir(number) }
        }
    }

    fun toggleBookmark(ayah: Int) {
        val surah = (_content.value as? Load.Ready)?.value?.surah ?: return
        viewModelScope.launch { repository.toggleBookmark(Bookmark(number, ayah, surah.name)) }
    }

    fun markRead(ayah: Int) {
        val surah = (_content.value as? Load.Ready)?.value?.surah ?: return
        viewModelScope.launch { repository.markRead(LastRead(number, ayah, surah.name)) }
    }

    fun play(ayah: Int) {
        val player = controller ?: return
        val content = (_content.value as? Load.Ready)?.value ?: return
        val qari = settings.value.qari
        val items = content.ayat.mapNotNull { item ->
            val uri = repository.localAudio(qari, number, item.number) ?: item.audio[qari] ?: return@mapNotNull null
            MediaItem.Builder()
                .setMediaId("$number:${item.number}")
                .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(Uri.parse(uri)).build())
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle("${content.surah.name} : ${item.number}").build(),
                )
                .build()
        }
        val index = items.indexOfFirst { it.mediaId == "$number:$ayah" }
        if (index < 0) return
        player.setMediaItems(items, index, 0L)
        player.prepare()
        player.play()
    }

    fun toggle() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playerError != null) player.prepare()
            player.play()
        }
    }

    fun previous() { controller?.seekToPreviousMediaItem() }
    fun next() { controller?.seekToNextMediaItem() }

    fun seek(fraction: Float) {
        val player = controller ?: return
        if (player.duration > 0) player.seekTo((player.duration * fraction).toLong())
    }

    fun cycleRepeat() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun update(transform: (IslamicSettings) -> IslamicSettings) = settingsRepository.update(transform)

    fun downloadAudio() = downloader.download(number, settings.value.qari)

    fun isDownloaded(surah: Int, qari: String, ayah: Int) = repository.localAudio(qari, surah, ayah) != null

    private fun refreshPlayer() {
        val player = controller ?: return
        val parts = player.currentMediaItem?.mediaId?.split(":")
        val duration = player.duration
        _player.value = PlayerState(
            surah = parts?.getOrNull(0)?.toIntOrNull() ?: 0,
            ayah = parts?.getOrNull(1)?.toIntOrNull() ?: 0,
            playing = player.isPlaying,
            position = if (duration > 0) (player.currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f,
            repeat = player.repeatMode,
            failed = player.playerError != null,
        )
    }

    override fun onCleared() {
        MediaController.releaseFuture(controllerFuture)
    }
}
