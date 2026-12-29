package com.huly.data

import android.content.Context
import com.huly.core.isNewerVersion
import com.huly.core.releaseNotes
import com.huly.domain.AppUpdate
import com.huly.domain.UpdateCheck
import com.huly.domain.UpdateRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Releases of this repository are the update channel. The app never shows or opens this address. */
private const val LATEST = "https://api.github.com/repos/tirtaargi-crypto/human-daily/releases/latest"

private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

@Singleton
class UpdateRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : UpdateRepository {
    private fun open(address: String, accept: String): HttpURLConnection =
        (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "huly-android")
        }

    override suspend fun check(currentVersion: String): UpdateCheck = withContext(Dispatchers.IO) {
        try {
            val connection = open(LATEST, "application/vnd.github+json")
            try {
                when (connection.responseCode) {
                    // Nothing has been released yet.
                    404 -> UpdateCheck.UpToDate
                    200 -> parse(connection.inputStream.bufferedReader().use { it.readText() }, currentVersion)
                    else -> UpdateCheck.Failed
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            UpdateCheck.Failed
        } catch (e: IllegalArgumentException) {
            // Includes a reply that is not valid JSON.
            UpdateCheck.Failed
        }
    }

    private fun parse(text: String, currentVersion: String): UpdateCheck {
        val release = Json.parseToJsonElement(text) as? JsonObject ?: return UpdateCheck.Failed
        val version = release.string("tag_name")?.removePrefix("v") ?: return UpdateCheck.Failed
        if (!isNewerVersion(version, currentVersion)) return UpdateCheck.UpToDate
        val asset = (release["assets"] as? JsonArray)
            ?.filterIsInstance<JsonObject>()
            ?.firstOrNull { it.string("name")?.endsWith(".apk") == true }
            ?: return UpdateCheck.UpToDate
        val url = asset.string("browser_download_url")?.takeIf { it.startsWith("https://") }
            ?: return UpdateCheck.Failed
        return UpdateCheck.Available(
            AppUpdate(
                version = version,
                notes = releaseNotes(release.string("body").orEmpty()),
                url = url,
                size = asset.string("size")?.toLongOrNull() ?: 0,
                sha256 = asset.string("digest")?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:"),
            ),
        )
    }

    override suspend fun download(update: AppUpdate, onProgress: (Float) -> Unit): String? =
        withContext(Dispatchers.IO) {
            val folder = File(context.cacheDir, "updates").apply { mkdirs() }
            folder.listFiles()?.forEach { it.delete() }
            val file = File(folder, "huly.apk")
            val digest = MessageDigest.getInstance("SHA-256")
            try {
                val connection = open(update.url, "application/octet-stream")
                try {
                    if (connection.responseCode != 200) return@withContext null
                    connection.inputStream.use { input ->
                        file.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var total = 0L
                            while (true) {
                                ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                total += read
                                if (update.size > 0) onProgress((total.toFloat() / update.size).coerceAtMost(1f))
                            }
                        }
                    }
                } finally {
                    connection.disconnect()
                }
            } catch (e: IOException) {
                file.delete()
                return@withContext null
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            if (verified(file, hash, update)) file.path else null.also { file.delete() }
        }

    /** Android itself also refuses a file signed with a different key from the installed app. */
    private fun verified(file: File, hash: String, update: AppUpdate): Boolean {
        if (update.size > 0 && file.length() != update.size) return false
        if (update.sha256 != null && !hash.equals(update.sha256, ignoreCase = true)) return false
        val info = context.packageManager.getPackageArchiveInfo(file.path, 0) ?: return false
        return info.packageName == context.packageName && info.versionName == update.version
    }
}
