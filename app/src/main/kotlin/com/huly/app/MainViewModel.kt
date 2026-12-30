package com.huly.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.core.AppModule
import com.huly.core.HomeLayout
import com.huly.core.Period
import com.huly.core.window
import com.huly.domain.DesignStyle
import com.huly.domain.GrowthRepository
import com.huly.domain.IslamicSettingsRepository
import com.huly.domain.LearningRepository
import com.huly.domain.PreferencesRepository
import com.huly.domain.QuranRepository
import com.huly.domain.TaskRepository
import com.huly.domain.ThemeMode
import com.huly.domain.UserPreferences
import com.huly.feature.profile.ProfileSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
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
    tasks: TaskRepository,
    growth: GrowthRepository,
    learning: LearningRepository,
) : ViewModel() {
    /** Null until the first read, so the splash can cover it and avoid a theme flash. */
    val preferences: StateFlow<UserPreferences?> =
        repository.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val islamic = islamicSettings.settings

    val lastRead = quran.history.map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val audioBytes = MutableStateFlow(0L)

    private val week = combine(tasks.tasks, growth.habits, learning.sessions) { list, habits, sessions ->
        val days = Period.WEEK.window(LocalDate.now())
        Triple(
            list.sumOf { task -> task.doneDates.count { it in days } },
            habits.sumOf { habit -> habit.checks.count { it in days } },
            sessions.filter { it.date in days }.sumOf { it.minutes },
        )
    }

    val summary: StateFlow<ProfileSummary> =
        combine(quran.bookmarks, quran.history, islamic, audioBytes, week) { bookmarks, history, settings, bytes, done ->
            ProfileSummary(bookmarks.size, history.size, settings.tasbih, bytes, done.first, done.second, done.third)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileSummary())

    fun setStyle(style: DesignStyle) = viewModelScope.launch { repository.setStyle(style) }
    fun setMode(mode: ThemeMode) = viewModelScope.launch { repository.setMode(mode) }
    fun setName(name: String) = viewModelScope.launch { repository.setName(name) }
    fun setPhoto(uri: String) = viewModelScope.launch { repository.setPhoto(uri) }
    fun updateHome(transform: (HomeLayout) -> HomeLayout) = viewModelScope.launch { repository.updateHome(transform) }
    fun setModuleShown(module: AppModule, shown: Boolean) = viewModelScope.launch {
        repository.updateHiddenModules { if (shown) it - module else it + module }
    }

    fun refreshStorage() = viewModelScope.launch { audioBytes.value = quran.audioBytes() }

    fun clearAudio() = viewModelScope.launch {
        quran.deleteAllAudio()
        audioBytes.value = quran.audioBytes()
    }
}
