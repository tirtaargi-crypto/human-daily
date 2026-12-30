package com.huly.feature.profile

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huly.designsystem.GroupDivider
import com.huly.designsystem.Huly
import com.huly.designsystem.HulySurface
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.R
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader
import com.huly.designsystem.SettingsGroup
import com.huly.designsystem.SettingsRow
import com.huly.domain.DesignStyle
import com.huly.domain.ThemeMode
import com.huly.domain.UserPreferences
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Real counts from stored records. The last three cover the past seven days. */
data class ProfileSummary(
    val bookmarks: Int = 0,
    val surahsRead: Int = 0,
    val tasbih: Int = 0,
    val audioBytes: Long = 0,
    val tasksDone: Int = 0,
    val habitTicks: Int = 0,
    val focusMinutes: Int = 0,
)

@Composable
fun ProfileScreen(
    preferences: UserPreferences,
    summary: ProfileSummary,
    account: String?,
    onName: (String) -> Unit,
    onPhoto: (String) -> Unit,
    onAppearance: () -> Unit,
    onPrayer: () -> Unit,
    onHomeLayout: () -> Unit,
    onModules: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacy: () -> Unit,
    onClearAudio: () -> Unit,
    onAccount: () -> Unit,
    onAbout: () -> Unit,
    onGallery: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var clearing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhoto(uri.toString())
    }
    val photo by produceState<ImageBitmap?>(null, preferences.photo) {
        value = withContext(Dispatchers.IO) {
            preferences.photo.takeIf { it.isNotEmpty() }?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() }
        }
    }
    val c = Huly.colors

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader("Profile")

        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(112.dp).clickable(onClickLabel = "Ganti foto") {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            ) {
                HulySurface(Modifier.size(112.dp), shape = CircleShape, color = c.accentSoft) {
                    val image = photo
                    if (image != null) {
                        Image(image, "Foto profil", Modifier.fillMaxSize().padding(4.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    } else {
                        Text(
                            preferences.name.trim().take(1).uppercase().ifEmpty { "h" },
                            Modifier.align(Alignment.Center),
                            color = c.textPrimary, style = MaterialTheme.typography.displaySmall,
                        )
                    }
                }
                Box(
                    Modifier.align(Alignment.BottomEnd).size(36.dp).background(c.accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_camera), null, Modifier.size(18.dp), tint = c.onAccent)
                }
            }
            Text(
                preferences.name.ifBlank { "Tambahkan nama" },
                Modifier.clickable(onClickLabel = "Ubah nama") {
                    draft = preferences.name
                    editing = true
                }.padding(8.dp),
                color = c.textPrimary, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
            )
        }

        SectionHeader("7 hari terakhir")
        Counts(
            listOf(
                summary.tasksDone to "Tugas selesai",
                summary.habitTicks to "Kebiasaan",
                summary.focusMinutes to "Menit fokus",
            ),
        )
        SectionHeader("Ibadah")
        Counts(
            listOf(
                summary.surahsRead to "Surah dibaca",
                summary.bookmarks to "Ayat ditandai",
                summary.tasbih to "Dzikir",
            ),
        )

        SectionHeader("Preferensi")
        SettingsGroup {
            val style = if (preferences.style == DesignStyle.CLAY) "Claymorphism" else "Neumorphism"
            val mode = when (preferences.mode) {
                ThemeMode.LIGHT -> "Terang"
                ThemeMode.DARK -> "Gelap"
                ThemeMode.SYSTEM -> "Ikuti sistem"
            }
            SettingsRow(R.drawable.ic_palette, "Tampilan", value = "$style · $mode", onClick = onAppearance)
            GroupDivider()
            GroupDivider()
            SettingsRow(R.drawable.ic_home, "Susunan Home", value = "Bagian, urutan, pintasan", onClick = onHomeLayout)
            GroupDivider()
            SettingsRow(R.drawable.ic_modules, "Modul", value = "Pilih yang ditampilkan", onClick = onModules)
            GroupDivider()
            SettingsRow(R.drawable.ic_bell, "Notifikasi", onClick = onNotifications)
            GroupDivider()
            SettingsRow(R.drawable.ic_prayer, "Salat dan adzan", value = "Lokasi, metode, pengingat", onClick = onPrayer)
        }

        SectionHeader("Data")
        SettingsGroup {
            SettingsRow(
                R.drawable.ic_cloud, "Akun dan cadangan", value = account ?: "Belum masuk", onClick = onAccount,
            )
            GroupDivider()
            val size = String.format(Locale.forLanguageTag("id-ID"), "%.1f MB", summary.audioBytes / 1_048_576.0)
            SettingsRow(
                R.drawable.ic_storage, "Audio offline", value = size,
                onClick = if (summary.audioBytes > 0) ({ clearing = true }) else null,
            )
            GroupDivider()
            SettingsRow(R.drawable.ic_info, "Privasi", value = "Apa yang disimpan", onClick = onPrivacy)
        }

        SectionHeader("Aplikasi")
        SettingsGroup {
            SettingsRow(R.drawable.ic_info, "Tentang HULY", onClick = onAbout)
            if (onGallery != null) {
                GroupDivider()
                SettingsRow(R.drawable.ic_modules, "Komponen (debug)", onClick = onGallery)
            }
        }
    }

    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Nama") },
            text = { HulyTextField(draft, { draft = it.take(40) }, "Nama panggilan", Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton({ onName(draft); editing = false }) { Text("Simpan") }
            },
            dismissButton = { TextButton({ editing = false }) { Text("Batal") } },
        )
    }
    if (clearing) {
        AlertDialog(
            onDismissRequest = { clearing = false },
            title = { Text("Hapus semua audio offline?") },
            confirmButton = { TextButton({ onClearAudio(); clearing = false }) { Text("Hapus") } },
            dismissButton = { TextButton({ clearing = false }) { Text("Batal") } },
        )
    }
}

@Composable
private fun Counts(items: List<Pair<Int, String>>) {
    val c = Huly.colors
    HulySurface(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(vertical = 16.dp)) {
            items.forEach { (count, label) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$count", color = c.textPrimary, style = MaterialTheme.typography.titleLarge)
                    Text(label, color = c.textSecondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
