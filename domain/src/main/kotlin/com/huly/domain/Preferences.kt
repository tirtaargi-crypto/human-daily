package com.huly.domain

import com.huly.core.AppModule
import com.huly.core.HomeLayout
import kotlinx.coroutines.flow.Flow

data class UserPreferences(
    val style: DesignStyle = DesignStyle.CLAY,
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val name: String = "",
    /** Absolute path of the profile photo, or empty. */
    val photo: String = "",
    val home: HomeLayout = HomeLayout(),
    /** Modules the user chose not to see. */
    val hiddenModules: Set<AppModule> = emptySet(),
)

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setStyle(style: DesignStyle)
    suspend fun setMode(mode: ThemeMode)
    suspend fun setName(name: String)
    suspend fun setPhoto(sourceUri: String)
    suspend fun updateHome(transform: (HomeLayout) -> HomeLayout)
    suspend fun updateHiddenModules(transform: (Set<AppModule>) -> Set<AppModule>)
}
