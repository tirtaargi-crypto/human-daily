package com.huly.data

import com.huly.core.AgeGroup
import com.huly.core.BodyArea
import com.huly.core.FitnessLevel
import com.huly.core.HealthProfile
import com.huly.core.Prayer
import com.huly.core.PrayerMethod
import com.huly.core.encodeNames
import com.huly.domain.HealthSettings
import com.huly.domain.IslamicSettings
import com.huly.domain.Place
import com.huly.domain.UserPreferences
import kotlinx.serialization.Serializable

/** 2 added tasks; 3 added notes, flashcards, focus sessions, habits and the journal. */
internal const val SNAPSHOT_VERSION = 3

/** The document stored in the `backups.data` column. New fields need defaults. */
@Serializable
internal data class Snapshot(
    val version: Int = SNAPSHOT_VERSION,
    val name: String = "",
    val tables: Tables = Tables(),
    val islamic: IslamicBackup = IslamicBackup(),
    val health: HealthBackup = HealthBackup(),
    /** Null in backups made before Home could be arranged. */
    val layout: LayoutBackup? = null,
)

/** Home arrangement and hidden modules, as comma separated names. */
@Serializable
internal data class LayoutBackup(
    val order: String,
    val hidden: String,
    val shortcuts: String,
    val hiddenModules: String,
)

internal fun UserPreferences.toLayoutBackup() = LayoutBackup(
    encodeNames(home.order), encodeNames(home.hidden), encodeNames(home.shortcuts), encodeNames(hiddenModules),
)

@Serializable
internal data class IslamicBackup(
    val placeName: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val zone: String? = null,
    val method: String = "",
    val hanafi: Boolean = false,
    val adhan: List<String> = emptyList(),
    val hijriOffset: Int = 0,
    val qari: String = "05",
    val arabicSize: Float = 28f,
    val showLatin: Boolean = true,
    val showTranslation: Boolean = true,
    val tasbih: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPhrase: Int = 0,
)

@Serializable
internal data class HealthBackup(
    val age: String? = null,
    val level: String = "",
    val minutes: Int = 20,
    val limitations: List<String> = emptyList(),
    val waterTarget: Int = 2000,
)

internal fun IslamicSettings.toBackup() = IslamicBackup(
    place?.name, place?.latitude ?: 0.0, place?.longitude ?: 0.0, place?.zone, method.name, hanafi,
    adhan.map { it.name }, hijriOffset, qari, arabicSize, showLatin, showTranslation, tasbih, tasbihTarget,
    tasbihPhrase,
)

internal fun IslamicBackup.toSettings() = IslamicSettings(
    place = placeName?.let { Place(it, latitude, longitude, zone) },
    method = PrayerMethod.entries.firstOrNull { it.name == method } ?: IslamicSettings().method,
    hanafi = hanafi,
    adhan = adhan.mapNotNull { name -> Prayer.entries.firstOrNull { it.name == name } }.toSet(),
    hijriOffset = hijriOffset,
    qari = qari,
    arabicSize = arabicSize,
    showLatin = showLatin,
    showTranslation = showTranslation,
    tasbih = tasbih,
    tasbihTarget = tasbihTarget,
    tasbihPhrase = tasbihPhrase,
)

internal fun HealthSettings.toBackup() = HealthBackup(
    profile?.age?.name, profile?.level?.name.orEmpty(), profile?.minutes ?: 20,
    profile?.limitations?.map { it.name }.orEmpty(), waterTargetMl,
)

internal fun HealthBackup.toSettings() = HealthSettings(
    profile = AgeGroup.entries.firstOrNull { it.name == age }?.let { group ->
        HealthProfile(
            group,
            FitnessLevel.entries.firstOrNull { it.name == level } ?: FitnessLevel.BEGINNER,
            minutes,
            limitations.mapNotNull { name -> BodyArea.entries.firstOrNull { it.name == name } }.toSet(),
        )
    },
    waterTargetMl = waterTarget,
)
