package com.huly.domain

import kotlinx.coroutines.flow.Flow

data class UserPreferences(
    val style: DesignStyle = DesignStyle.CLAY,
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val name: String = "",
    /** Absolute path of the profile photo, or empty. */
    val photo: String = "",
)

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setStyle(style: DesignStyle)
    suspend fun setMode(mode: ThemeMode)
    suspend fun setName(name: String)
    suspend fun setPhoto(sourceUri: String)
}
