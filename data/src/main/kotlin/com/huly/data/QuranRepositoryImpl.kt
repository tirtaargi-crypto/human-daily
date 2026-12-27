package com.huly.data

import android.content.Context
import android.net.Uri
import com.huly.domain.Bookmark
import com.huly.domain.LastRead
import com.huly.domain.QuranRepository
import com.huly.domain.SearchHit
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val BASE = "https://equran.id/api"

@Singleton
class QuranRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
    private val dao: QuranDao,
) : QuranRepository {
    private val files = QuranFiles(context)
    private val client by lazy {
        HttpClient(Android) {
            expectSuccess = true
            install(HttpTimeout) {
                connectTimeoutMillis = 15_000
                requestTimeoutMillis = 30_000
            }
        }
    }

    override val bookmarks = dao.bookmarks().map { list -> list.map { Bookmark(it.surah, it.ayah, it.surahName) } }
    override val history = dao.reading().map { list -> list.map { LastRead(it.surah, it.ayah, it.surahName) } }

    /** Offline first: a stored copy wins, the network fills gaps. */
    private suspend fun <T : Any> cached(name: String, path: String, parse: (String) -> T): T =
        withContext(Dispatchers.IO) {
            val file = files.text(name)
            val stored = if (file.exists()) runCatching { parse(file.readText()) }.getOrNull() else null
            stored ?: run {
                val body = client.get("$BASE/$path").bodyAsText()
                val value = parse(body)
                files.write(file, body)
                value
            }
        }

    override suspend fun surahs() = cached("surahs", "v2/surat", ::parseSurahList)

    override suspend fun surah(number: Int) =
        cached("surah-$number", "v2/surat/$number") { parseSurah(it, number) }

    override suspend fun tafsir(number: Int) = cached("tafsir-$number", "v2/tafsir/$number", ::parseTafsir)

    override suspend fun doa() = cached("doa", "doa", ::parseDoa)

    override suspend fun searchTranslations(query: String): List<SearchHit> = withContext(Dispatchers.IO) {
        (1..114).asSequence()
            .filter { files.text("surah-$it").exists() }
            .flatMap { number ->
                val content = runCatching { parseSurah(files.text("surah-$number").readText(), number) }.getOrNull()
                content?.ayat.orEmpty().asSequence()
                    .filter { it.translation.contains(query, ignoreCase = true) }
                    .map { SearchHit(number, it.number, content!!.surah.name, it.translation) }
            }
            .take(50)
            .toList()
    }

    override suspend fun toggleBookmark(bookmark: Bookmark) {
        if (dao.countBookmark(bookmark.surah, bookmark.ayah) > 0) {
            dao.removeBookmark(bookmark.surah, bookmark.ayah)
        } else {
            dao.addBookmark(
                BookmarkEntity(bookmark.surah, bookmark.ayah, bookmark.surahName, System.currentTimeMillis()),
            )
        }
    }

    override suspend fun markRead(lastRead: LastRead) = dao.saveReading(
        ReadingEntity(lastRead.surah, lastRead.ayah, lastRead.surahName, System.currentTimeMillis()),
    )

    override fun localAudio(qari: String, surah: Int, ayah: Int): String? =
        files.audio(qari, surah, ayah).takeIf { it.exists() }?.let { Uri.fromFile(it).toString() }

    override suspend fun audioBytes(): Long = withContext(Dispatchers.IO) {
        files.audioRoot.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
    }

    override suspend fun deleteAllAudio() {
        withContext(Dispatchers.IO) { files.audioRoot.deleteRecursively() }
    }
}
