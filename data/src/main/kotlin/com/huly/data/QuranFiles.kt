package com.huly.data

import android.content.Context
import com.huly.domain.Ayah
import com.huly.domain.Doa
import com.huly.domain.Surah
import com.huly.domain.SurahContent
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

// Response shapes of the EQuran.id API (https://equran.id/apidev/v2). Text is never edited here.
@Serializable
internal data class Envelope<T>(val data: T)

@Serializable
internal data class SurahDto(
    val nomor: Int,
    val nama: String,
    val namaLatin: String,
    val jumlahAyat: Int,
    val tempatTurun: String = "",
    val arti: String = "",
    val ayat: List<AyahDto> = emptyList(),
) {
    fun toSurah() = Surah(nomor, namaLatin, nama, jumlahAyat, tempatTurun, arti)
}

@Serializable
internal data class AyahDto(
    val nomorAyat: Int,
    val teksArab: String,
    val teksLatin: String = "",
    val teksIndonesia: String,
    val audio: Map<String, String> = emptyMap(),
)

@Serializable
internal data class TafsirListDto(val tafsir: List<TafsirDto>)

@Serializable
internal data class TafsirDto(val ayat: Int, val teks: String)

@Serializable
internal data class DoaDto(
    val id: Int,
    val nama: String,
    val ar: String = "",
    val tr: String = "",
    val idn: String = "",
    val grup: String = "",
    val tentang: String = "",
)

private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

// Each parser rejects incomplete data so that it is never cached.
internal fun parseSurahList(body: String): List<Surah> {
    val list = json.decodeFromString<Envelope<List<SurahDto>>>(body).data
    require(list.size == 114) { "Expected 114 surahs" }
    return list.map { it.toSurah() }
}

internal fun parseSurah(body: String, number: Int): SurahContent {
    val dto = json.decodeFromString<Envelope<SurahDto>>(body).data
    require(dto.nomor == number && dto.ayat.size == dto.jumlahAyat) { "Incomplete surah $number" }
    return SurahContent(
        dto.toSurah(),
        dto.ayat.map { Ayah(it.nomorAyat, it.teksArab, it.teksLatin, it.teksIndonesia, it.audio) },
    )
}

internal fun parseTafsir(body: String): Map<Int, String> {
    val list = json.decodeFromString<Envelope<TafsirListDto>>(body).data.tafsir
    require(list.isNotEmpty())
    return list.associate { it.ayat to it.teks }
}

internal fun parseDoa(body: String): List<Doa> {
    val list = json.decodeFromString<Envelope<List<DoaDto>>>(body).data
    require(list.isNotEmpty())
    return list.map { Doa(it.id, it.nama, it.ar, it.tr, it.idn, it.grup, it.tentang) }
}

internal class QuranFiles(context: Context) {
    private val root = File(context.filesDir, "quran")
    val audioRoot = File(root, "audio")

    fun text(name: String) = File(root, "$name.json")
    fun audio(qari: String, surah: Int, ayah: Int) = File(audioRoot, "$qari/$surah-$ayah.mp3")

    fun write(file: File, body: String) {
        file.parentFile?.mkdirs()
        val temp = File(file.path + ".tmp")
        temp.writeText(body)
        check(temp.renameTo(file)) { "Cannot save ${file.name}" }
    }
}
