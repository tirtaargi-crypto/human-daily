package com.huly.data

import android.content.Context
import com.huly.core.Prayer
import com.huly.core.PrayerMethod
import com.huly.domain.IslamicSettings
import com.huly.domain.IslamicSettingsRepository
import com.huly.domain.Place
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** SharedPreferences so that the adhan receiver can read it synchronously. */
@Singleton
class IslamicSettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) : IslamicSettingsRepository {
    private val prefs = context.getSharedPreferences("islamic", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    override val settings: StateFlow<IslamicSettings> = state.asStateFlow()

    @Synchronized
    override fun update(transform: (IslamicSettings) -> IslamicSettings) {
        val next = transform(state.value)
        write(next)
        state.value = next
    }

    private fun read(): IslamicSettings {
        val d = IslamicSettings()
        val place = prefs.getString("placeName", null)?.let {
            Place(
                it,
                prefs.getFloat("latitude", 0f).toDouble(),
                prefs.getFloat("longitude", 0f).toDouble(),
                prefs.getString("zone", null),
            )
        }
        return IslamicSettings(
            place = place,
            method = PrayerMethod.entries.firstOrNull { it.name == prefs.getString("method", null) } ?: d.method,
            hanafi = prefs.getBoolean("hanafi", d.hanafi),
            adhan = prefs.getStringSet("adhan", emptySet()).orEmpty()
                .mapNotNull { name -> Prayer.entries.firstOrNull { it.name == name } }.toSet(),
            hijriOffset = prefs.getInt("hijriOffset", d.hijriOffset),
            qari = prefs.getString("qari", null) ?: d.qari,
            arabicSize = prefs.getFloat("arabicSize", d.arabicSize),
            showLatin = prefs.getBoolean("showLatin", d.showLatin),
            showTranslation = prefs.getBoolean("showTranslation", d.showTranslation),
            tasbih = prefs.getInt("tasbih", 0),
            tasbihTarget = prefs.getInt("tasbihTarget", d.tasbihTarget),
            tasbihPhrase = prefs.getInt("tasbihPhrase", 0),
        )
    }

    private fun write(s: IslamicSettings) {
        prefs.edit()
            .putString("placeName", s.place?.name)
            .putFloat("latitude", s.place?.latitude?.toFloat() ?: 0f)
            .putFloat("longitude", s.place?.longitude?.toFloat() ?: 0f)
            .putString("zone", s.place?.zone)
            .putString("method", s.method.name)
            .putBoolean("hanafi", s.hanafi)
            .putStringSet("adhan", s.adhan.map { it.name }.toSet())
            .putInt("hijriOffset", s.hijriOffset)
            .putString("qari", s.qari)
            .putFloat("arabicSize", s.arabicSize)
            .putBoolean("showLatin", s.showLatin)
            .putBoolean("showTranslation", s.showTranslation)
            .putInt("tasbih", s.tasbih)
            .putInt("tasbihTarget", s.tasbihTarget)
            .putInt("tasbihPhrase", s.tasbihPhrase)
            .apply()
    }
}
