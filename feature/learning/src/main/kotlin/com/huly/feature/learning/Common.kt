package com.huly.feature.learning

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.huly.designsystem.Huly

/** Explains and fixes whatever stops the end of a phase from being announced on time. */
@Composable
internal fun TimerPermissions() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(true) }
    var exact by remember { mutableStateOf(true) }
    var refused by remember { mutableStateOf(false) }
    fun check() {
        allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        exact = PomodoroAlarm.canScheduleExact(context)
    }
    LifecycleResumeEffect(Unit) {
        check()
        onPauseOrDispose {}
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refused = !granted
        check()
    }

    if (!allowed) {
        Text(
            "Notifikasi belum diizinkan, jadi akhir sesi tidak diberitahukan.",
            color = Huly.colors.warning, style = MaterialTheme.typography.bodySmall,
        )
        TextButton({
            if (Build.VERSION.SDK_INT >= 33 && !refused) {
                ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }
            }
        }) { Text("Izinkan notifikasi") }
    } else if (!exact) {
        Text(
            "Pemberitahuan bisa terlambat beberapa menit saat aplikasi ditutup.",
            color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodySmall,
        )
        TextButton({
            if (Build.VERSION.SDK_INT >= 31) {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${context.packageName}"),
                        ),
                    )
                }
            }
        }) { Text("Izinkan alarm tepat waktu") }
    }
}
