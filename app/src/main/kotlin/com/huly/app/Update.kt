package com.huly.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyProgress
import com.huly.domain.AppUpdate
import com.huly.domain.UpdateCheck
import com.huly.domain.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SNOOZE = 24 * 60 * 60 * 1000L

/** How often returning to the app looks for a release again. */
private const val RECHECK = 60 * 60 * 1000L

data class UpdateUi(
    val update: AppUpdate? = null,
    val visible: Boolean = false,
    /** Set while downloading. */
    val progress: Float? = null,
    /** The verified installer, once downloaded. */
    val file: String? = null,
    val error: String? = null,
    val checking: Boolean = false,
    /** Answer to a check the user started. */
    val message: String? = null,
)

@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val repository: UpdateRepository,
    @ApplicationContext context: Context,
) : ViewModel() {
    private val prefs = context.getSharedPreferences("update", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(UpdateUi())
    val ui = state.asStateFlow()
    private var download: Job? = null
    private var checkedAt = 0L

    init {
        // A debug build is signed differently, so a release could not be installed over it.
        if (!BuildConfig.DEBUG) check(manual = false)
    }

    fun check(manual: Boolean) {
        if (state.value.checking || download?.isActive == true) return
        checkedAt = System.currentTimeMillis()
        state.update { it.copy(checking = true, message = null) }
        viewModelScope.launch {
            when (val result = repository.check(BuildConfig.VERSION_NAME)) {
                is UpdateCheck.Available -> {
                    val version = result.update.version
                    val snoozed = prefs.getString("version", null) == version &&
                        System.currentTimeMillis() - prefs.getLong("at", 0) < SNOOZE
                    state.value = UpdateUi(update = result.update, visible = manual || !snoozed)
                }
                UpdateCheck.UpToDate -> state.value =
                    UpdateUi(message = if (manual) "Aplikasi sudah versi terbaru" else null)
                UpdateCheck.Failed -> state.value =
                    UpdateUi(message = if (manual) "Tidak bisa memeriksa. Periksa koneksi Anda." else null)
            }
        }
    }

    /** The app may stay in memory for days, so look again when the user comes back to it. */
    fun resumed() {
        val now = state.value
        if (BuildConfig.DEBUG || now.visible || now.file != null) return
        if (System.currentTimeMillis() - checkedAt >= RECHECK) check(manual = false)
    }

    fun start() {
        val update = state.value.update ?: return
        if (download?.isActive == true) return
        state.update { it.copy(progress = 0f, error = null) }
        download = viewModelScope.launch {
            val file = runCatching {
                repository.download(update) { value -> state.update { it.copy(progress = value) } }
            }.getOrNull()
            state.update {
                it.copy(
                    progress = null,
                    file = file,
                    error = if (file == null) "Unduhan gagal. Coba lagi." else null,
                )
            }
        }
    }

    fun later() {
        download?.cancel()
        state.value.update?.let {
            prefs.edit().putString("version", it.version).putLong("at", System.currentTimeMillis()).apply()
        }
        state.update { it.copy(visible = false, progress = null) }
    }
}

/** Hands the file to Android, which asks the user to confirm. No app can skip that step here. */
private fun install(context: Context, path: String) {
    runCatching {
        val intent = if (!context.packageManager.canRequestPackageInstalls()) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        } else {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", File(path))
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun UpdateDialog(ui: UpdateUi, onStart: () -> Unit, onLater: () -> Unit) {
    val update = ui.update ?: return
    if (!ui.visible) return
    val context = LocalContext.current
    val c = Huly.colors
    LaunchedEffect(ui.file) { ui.file?.let { install(context, it) } }

    AlertDialog(
        onDismissRequest = onLater,
        title = { Text("Update tersedia: versi ${update.version}") },
        text = {
            Column(
                Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (update.notes.isNotEmpty()) {
                    Text("Yang baru", style = MaterialTheme.typography.titleSmall)
                    update.notes.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                }
                ui.progress?.let {
                    HulyProgress(it, "Mengunduh pembaruan")
                    Text("Mengunduh ${(it * 100).toInt()}%", color = c.textSecondary)
                }
                if (ui.file != null) {
                    Text(
                        "Unduhan selesai. Tekan Pasang. Bila diminta, izinkan huly memasang aplikasi, " +
                            "lalu kembali ke sini.",
                        color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
                    )
                }
                ui.error?.let { Text(it, color = c.error) }
            }
        },
        confirmButton = {
            val file = ui.file
            if (file != null) {
                TextButton({ install(context, file) }) { Text("Pasang") }
            } else {
                TextButton(onStart, enabled = ui.progress == null) { Text("Update sekarang") }
            }
        },
        dismissButton = { TextButton(onLater) { Text("Nanti") } },
    )
}
