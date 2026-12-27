package com.huly.domain

import com.huly.core.Prayer
import com.huly.core.PrayerMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class Surah(
    val number: Int,
    val name: String,
    val arabic: String,
    val ayahCount: Int,
    val revelation: String,
    val meaning: String,
)

data class Ayah(
    val number: Int,
    val arabic: String,
    val latin: String,
    val translation: String,
    /** Reciter code to audio URL. */
    val audio: Map<String, String>,
)

data class SurahContent(val surah: Surah, val ayat: List<Ayah>)

data class Doa(
    val id: Int,
    val title: String,
    val arabic: String,
    val latin: String,
    val meaning: String,
    val group: String,
    val source: String,
)

data class Bookmark(val surah: Int, val ayah: Int, val surahName: String)
data class LastRead(val surah: Int, val ayah: Int, val surahName: String)
data class SearchHit(val surah: Int, val ayah: Int, val surahName: String, val snippet: String)

interface QuranRepository {
    val bookmarks: Flow<List<Bookmark>>
    val history: Flow<List<LastRead>>
    suspend fun surahs(): List<Surah>
    suspend fun surah(number: Int): SurahContent
    suspend fun tafsir(number: Int): Map<Int, String>
    suspend fun doa(): List<Doa>
    /** Searches the translation of surahs already stored on the device. */
    suspend fun searchTranslations(query: String): List<SearchHit>
    suspend fun toggleBookmark(bookmark: Bookmark)
    suspend fun markRead(lastRead: LastRead)
    fun localAudio(qari: String, surah: Int, ayah: Int): String?
    suspend fun audioBytes(): Long
    suspend fun deleteAllAudio()
}

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Running(val done: Int, val total: Int) : DownloadState
    data object Failed : DownloadState
}

interface AudioDownloader {
    fun download(surah: Int, qari: String)
    fun state(surah: Int, qari: String): Flow<DownloadState>
}

/** [zone] null means the device time zone. */
data class Place(val name: String, val latitude: Double, val longitude: Double, val zone: String? = null)

data class IslamicSettings(
    val place: Place? = null,
    val method: PrayerMethod = PrayerMethod.KEMENAG,
    val hanafi: Boolean = false,
    val adhan: Set<Prayer> = emptySet(),
    val hijriOffset: Int = 0,
    val qari: String = "05",
    val arabicSize: Float = 28f,
    val showLatin: Boolean = true,
    val showTranslation: Boolean = true,
    val tasbih: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPhrase: Int = 0,
)

interface IslamicSettingsRepository {
    val settings: StateFlow<IslamicSettings>
    fun update(transform: (IslamicSettings) -> IslamicSettings)
}
