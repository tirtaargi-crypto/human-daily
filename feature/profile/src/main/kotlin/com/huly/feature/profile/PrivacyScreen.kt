package com.huly.feature.profile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader

/** What is stored where. Keep this true when the app starts sending or storing something new. */
private val facts = listOf(
    "Di HP ini" to
        "Catatan, jurnal, tugas, keuangan, kesehatan, kebiasaan, dan pengaturan ibadah disimpan di HP ini.",
    "Di server" to
        "Data dikirim ke server hanya kalau kamu masuk akun lalu mencadangkan, secara manual atau otomatis. " +
        "Cadangan hanya bisa dibuka akunmu, tetapi tidak dienkripsi ujung ke ujung. Cadangan bisa dihapus " +
        "di Akun dan cadangan.",
    "Lokasi" to
        "Dipakai untuk jadwal salat dan kiblat, dihitung di HP. Lokasi salat yang tersimpan ikut dalam cadangan.",
    "Internet" to
        "Selain cadangan, internet dipakai untuk mengunduh teks dan audio Al-Qur'an serta doa, dan untuk " +
        "memeriksa pembaruan aplikasi.",
)

@Composable
fun PrivacyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScreenHeader("Privasi", onBack = onBack)
        facts.forEach { (title, text) ->
            SectionHeader(title)
            Text(text, color = Huly.colors.textPrimary, style = MaterialTheme.typography.bodyLarge)
        }
        HulyButton(
            "Atur izin aplikasi",
            {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}"),
                        ),
                    )
                }
            },
            Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.SECONDARY,
        )
    }
}
