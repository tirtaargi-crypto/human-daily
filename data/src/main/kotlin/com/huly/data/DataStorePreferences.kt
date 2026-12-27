package com.huly.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.huly.domain.DesignStyle
import com.huly.domain.PreferencesRepository
import com.huly.domain.ThemeMode
import com.huly.domain.UserPreferences
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("huly_preferences")
private val STYLE = stringPreferencesKey("style")
private val MODE = stringPreferencesKey("mode")
private val NAME = stringPreferencesKey("name")

@Singleton
class DataStorePreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) : PreferencesRepository {
    override val preferences: Flow<UserPreferences> = context.store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            UserPreferences(
                style = DesignStyle.entries.firstOrNull { it.name == p[STYLE] } ?: DesignStyle.CLAY,
                mode = ThemeMode.entries.firstOrNull { it.name == p[MODE] } ?: ThemeMode.SYSTEM,
                name = p[NAME].orEmpty(),
            )
        }

    override suspend fun setStyle(style: DesignStyle) = put(STYLE, style.name)
    override suspend fun setMode(mode: ThemeMode) = put(MODE, mode.name)
    override suspend fun setName(name: String) = put(NAME, name.trim().take(40))

    private suspend fun put(key: Preferences.Key<String>, value: String) {
        context.store.edit { it[key] = value }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds abstract fun preferences(impl: DataStorePreferences): PreferencesRepository
}
