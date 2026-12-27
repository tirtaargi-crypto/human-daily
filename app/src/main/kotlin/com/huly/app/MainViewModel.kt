package com.huly.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.domain.DesignStyle
import com.huly.domain.PreferencesRepository
import com.huly.domain.ThemeMode
import com.huly.domain.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(private val repository: PreferencesRepository) : ViewModel() {
    /** Null until the first read, so the splash can cover it and avoid a theme flash. */
    val preferences: StateFlow<UserPreferences?> =
        repository.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setStyle(style: DesignStyle) = viewModelScope.launch { repository.setStyle(style) }
    fun setMode(mode: ThemeMode) = viewModelScope.launch { repository.setMode(mode) }
    fun setName(name: String) = viewModelScope.launch { repository.setName(name) }
}
