package com.huly.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.huly.domain.AudioDownloader
import com.huly.domain.DownloadState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.net.URL
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AudioDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val surah = inputData.getInt("surah", 0)
        val qari = inputData.getString("qari") ?: return@withContext Result.failure()
        val files = QuranFiles(applicationContext)
        val content = runCatching { parseSurah(files.text("surah-$surah").readText(), surah) }.getOrNull()
            ?: return@withContext Result.failure()
        try {
            content.ayat.forEachIndexed { index, ayah ->
                ensureActive()
                val target = files.audio(qari, surah, ayah.number)
                if (!target.exists()) {
                    val url = ayah.audio[qari]?.takeIf { it.startsWith("https://") }
                        ?: return@withContext Result.failure()
                    save(url, target)
                }
                setProgress(workDataOf("done" to index + 1, "total" to content.ayat.size))
            }
            Result.success()
        } catch (e: IOException) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private fun save(url: String, target: File) {
        target.parentFile?.mkdirs()
        val temp = File(target.path + ".tmp")
        val connection = URL(url).openConnection().apply { connectTimeout = 15_000; readTimeout = 30_000 }
        connection.getInputStream().use { input -> temp.outputStream().use { input.copyTo(it) } }
        if (!temp.renameTo(target)) throw IOException("Cannot save audio")
    }
}

@Singleton
class WorkAudioDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
) : AudioDownloader {
    private fun name(surah: Int, qari: String) = "audio-$qari-$surah"

    override fun download(surah: Int, qari: String) {
        val request = OneTimeWorkRequestBuilder<AudioDownloadWorker>()
            .setInputData(workDataOf("surah" to surah, "qari" to qari))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(name(surah, qari), ExistingWorkPolicy.REPLACE, request)
    }

    override fun state(surah: Int, qari: String): Flow<DownloadState> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(name(surah, qari)).map { infos ->
            val info = infos.firstOrNull() ?: return@map DownloadState.Idle
            when (info.state) {
                WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING, WorkInfo.State.BLOCKED ->
                    DownloadState.Running(info.progress.getInt("done", 0), info.progress.getInt("total", 0))
                WorkInfo.State.FAILED -> DownloadState.Failed
                else -> DownloadState.Idle
            }
        }
}
