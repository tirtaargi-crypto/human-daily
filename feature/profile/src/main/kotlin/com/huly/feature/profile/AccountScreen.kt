package com.huly.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.HulySwitch
import com.huly.designsystem.HulyTextField
import com.huly.designsystem.IndonesianLocale
import com.huly.designsystem.ScreenHeader
import com.huly.domain.BackupState
import com.huly.domain.RemoteBackup
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class AccountUi(
    val email: String? = null,
    val backup: BackupState = BackupState(),
    val busy: Boolean = false,
    val message: String? = null,
    val failed: Boolean = false,
    /** Set when the server copy is one this phone has not seen. */
    val conflict: RemoteBackup? = null,
)

data class AccountActions(
    val signIn: (email: String, password: String) -> Unit,
    val signUp: (email: String, password: String) -> Unit,
    val signOut: () -> Unit,
    val backup: (overwrite: Boolean) -> Unit,
    val restore: () -> Unit,
    val delete: () -> Unit,
    val setAuto: (Boolean) -> Unit,
    val dismissConflict: () -> Unit,
)

private val timeFormat = DateTimeFormatter.ofPattern("d MMMM yyyy, HH.mm", IndonesianLocale)

private fun timeText(instant: Instant): String = timeFormat.format(instant.atZone(ZoneId.systemDefault()))

@Composable
fun AccountScreen(ui: AccountUi, actions: AccountActions, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val c = Huly.colors
    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader("Akun dan cadangan", onBack = onBack)
        if (ui.email == null) SignedOut(ui, actions) else SignedIn(ui, actions)
        ui.message?.let {
            Text(it, color = if (ui.failed) c.error else c.textPrimary, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            "Yang dicadangkan: catatan, flashcard, sesi fokus, kebiasaan, jurnal, tugas, keuangan, kesehatan, " +
                "ayat ditandai, riwayat baca, pengaturan ibadah, dan nama. Foto profil dan audio tidak ikut. " +
                "Cadangan hanya bisa dibuka akunmu, tetapi tidak dienkripsi ujung ke ujung.",
            color = c.textSecondary, style = MaterialTheme.typography.bodySmall,
        )
    }

    ui.conflict?.let { remote ->
        AlertDialog(
            onDismissRequest = actions.dismissConflict,
            title = { Text("Sudah ada cadangan lain") },
            text = {
                Text(
                    "Server menyimpan cadangan dari ${remote.device.ifBlank { "perangkat lain" }}, " +
                        "${timeText(remote.updatedAt)}. Pulihkan akan mengganti data di HP ini. " +
                        "Timpa akan mengganti cadangan di server.",
                )
            },
            confirmButton = { TextButton(actions.restore) { Text("Pulihkan") } },
            dismissButton = {
                Row {
                    TextButton(actions.dismissConflict) { Text("Batal") }
                    TextButton({ actions.backup(true) }) { Text("Timpa") }
                }
            },
        )
    }
}

@Composable
private fun SignedOut(ui: AccountUi, actions: AccountActions) {
    var email by rememberSaveable { mutableStateOf("") }
    // Deliberately not saved with the screen state.
    var password by remember { mutableStateOf("") }
    val validEmail = email.trim().let { '@' in it && '.' in it.substringAfter('@') }

    Text(
        "Akun tidak wajib. Dengan akun, data bisa dicadangkan dan dipulihkan di HP baru.",
        color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodyMedium,
    )
    HulyTextField(
        email, { email = it.take(120) }, "Email", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Email,
    )
    HulyTextField(
        password, { password = it.take(72) }, "Password (minimal 8 karakter)", Modifier.fillMaxWidth(),
        keyboardType = KeyboardType.Password, secret = true,
    )
    HulyButton(
        "Masuk", { actions.signIn(email, password) }, Modifier.fillMaxWidth(),
        enabled = validEmail && password.isNotEmpty() && !ui.busy, loading = ui.busy,
    )
    HulyButton(
        "Daftar akun baru", { actions.signUp(email, password) }, Modifier.fillMaxWidth(),
        kind = ButtonKind.SECONDARY, enabled = validEmail && password.length >= 8 && !ui.busy,
    )
}

@Composable
private fun SignedIn(ui: AccountUi, actions: AccountActions) {
    val c = Huly.colors
    var restoring by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    Text(ui.email.orEmpty(), color = c.textPrimary, style = MaterialTheme.typography.titleLarge)
    Text(
        ui.backup.lastBackup?.let { "Cadangan terakhir ${timeText(it)}" } ?: "Belum pernah dicadangkan dari HP ini",
        color = c.textSecondary, style = MaterialTheme.typography.bodyMedium,
    )
    HulyButton(
        "Cadangkan sekarang", { actions.backup(false) }, Modifier.fillMaxWidth(),
        enabled = !ui.busy, loading = ui.busy,
    )
    HulyButton(
        "Pulihkan ke HP ini", { restoring = true }, Modifier.fillMaxWidth(),
        kind = ButtonKind.SECONDARY, enabled = !ui.busy,
    )
    HulySwitch("Cadangkan otomatis setiap hari", ui.backup.auto, actions.setAuto, enabled = !ui.busy)
    TextButton({ actions.signOut() }, enabled = !ui.busy) { Text("Keluar") }
    TextButton({ deleting = true }, enabled = !ui.busy) { Text("Hapus cadangan di server", color = c.error) }

    if (restoring) {
        AlertDialog(
            onDismissRequest = { restoring = false },
            title = { Text("Pulihkan cadangan?") },
            text = { Text("Data di HP ini akan diganti dengan data dari cadangan.") },
            confirmButton = {
                TextButton({
                    restoring = false
                    actions.restore()
                }) { Text("Pulihkan") }
            },
            dismissButton = { TextButton({ restoring = false }) { Text("Batal") } },
        )
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Hapus cadangan di server?") },
            text = { Text("Data di HP ini tetap ada. Cadangan otomatis akan dimatikan.") },
            confirmButton = {
                TextButton({
                    deleting = false
                    actions.delete()
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Batal") } },
        )
    }
}
