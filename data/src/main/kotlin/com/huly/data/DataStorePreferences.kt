package com.huly.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.huly.core.AppModule
import com.huly.core.HomeLayout
import com.huly.core.decodeLayout
import com.huly.core.decodeModules
import com.huly.core.encodeNames
import com.huly.domain.DesignStyle
import com.huly.domain.PreferencesRepository
import com.huly.domain.ThemeMode
import com.huly.domain.UserPreferences
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.store by preferencesDataStore("huly_preferences")
private val STYLE = stringPreferencesKey("style")
private val MODE = stringPreferencesKey("mode")
private val NAME = stringPreferencesKey("name")
private val PHOTO = stringPreferencesKey("photo")
private val HOME_ORDER = stringPreferencesKey("homeOrder")
private val HOME_HIDDEN = stringPreferencesKey("homeHidden")
private val HOME_SHORTCUTS = stringPreferencesKey("homeShortcuts")
private val HIDDEN_MODULES = stringPreferencesKey("hiddenModules")

private fun Preferences.home() = decodeLayout(this[HOME_ORDER], this[HOME_HIDDEN], this[HOME_SHORTCUTS])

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
                photo = p[PHOTO].orEmpty(),
                home = p.home(),
                hiddenModules = decodeModules(p[HIDDEN_MODULES]),
            )
        }

    override suspend fun setStyle(style: DesignStyle) = put(STYLE, style.name)
    override suspend fun setMode(mode: ThemeMode) = put(MODE, mode.name)
    override suspend fun setName(name: String) = put(NAME, name.trim().take(40))

    override suspend fun setPhoto(sourceUri: String) = withContext(Dispatchers.IO) {
        val bitmap = decodeScaled(Uri.parse(sourceUri)) ?: return@withContext
        // A new file name each time makes the UI reload it.
        val target = File(context.filesDir, "profile-${System.currentTimeMillis()}.jpg")
        target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        context.filesDir.listFiles { f -> f.name.startsWith("profile-") && f != target }?.forEach { it.delete() }
        put(PHOTO, target.absolutePath)
    }

    override suspend fun updateHome(transform: (HomeLayout) -> HomeLayout) {
        context.store.edit { p ->
            val next = transform(p.home())
            p[HOME_ORDER] = encodeNames(next.order)
            p[HOME_HIDDEN] = encodeNames(next.hidden)
            p[HOME_SHORTCUTS] = encodeNames(next.shortcuts)
        }
    }

    override suspend fun updateHiddenModules(transform: (Set<AppModule>) -> Set<AppModule>) {
        context.store.edit { p -> p[HIDDEN_MODULES] = encodeNames(transform(decodeModules(p[HIDDEN_MODULES]))) }
    }

    private fun decodeScaled(uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= 28) {
            // ImageDecoder also applies the EXIF rotation.
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(max(1, max(info.size.width, info.size.height) / 512))
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply {
                inSampleSize = max(1, max(bounds.outWidth, bounds.outHeight) / 512)
            }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }
    }.getOrNull()

    private suspend fun put(key: Preferences.Key<String>, value: String) {
        context.store.edit { it[key] = value }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds abstract fun preferences(impl: DataStorePreferences): PreferencesRepository
}
