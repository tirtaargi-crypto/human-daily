package com.huly.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.domain.DesignStyle
import com.huly.domain.IslamicSettingsRepository
import com.huly.domain.PreferencesRepository
import com.huly.domain.QuranRepository
import com.huly.domain.ThemeMode
import com.huly.domain.UserPreferences
import com.huly.feature.profile.ProfileSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: PreferencesRepository,
    private val quran: QuranRepository,
    islamicSettings: IslamicSettingsRepository,
) : ViewModel() {
    /** Null until the first read, so the splash can cover it and avoid a theme flash. */
    val preferences: StateFlow<UserPreferences?> =
        repository.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val islamic = islamicSettings.settings

    val lastRead = quran.history.map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val audioBytes = MutableStateFlow(0L)

    val summary: StateFlow<ProfileSummary> =
        combine(quran.bookmarks, quran.history, islamic, audioBytes) { bookmarks, history, settings, bytes ->
            ProfileSummary(bookmarks.size, history.size, settings.tasbih, bytes)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileSummary(0, 0, 0, 0L))

    fun setStyle(style: DesignStyle) = viewModelScope.launch { repository.setStyle(style) }
    fun setMode(mode: ThemeMode) = viewModelScope.launch { repository.setMode(mode) }
    fun setName(name: String) = viewModelScope.launch { repository.setName(name) }
    fun setPhoto(uri: String) = viewModelScope.launch { repository.setPhoto(uri) }

    fun refreshStorage() = viewModelScope.launch { audioBytes.value = quran.audioBytes() }

    fun clearAudio() = viewModelScope.launch {
        quran.deleteAllAudio()
        audioBytes.value = quran.audioBytes()
    }
}
