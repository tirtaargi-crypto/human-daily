package com.huly.feature.profile

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.huly.designsystem.ButtonKind
import com.huly.designsystem.Huly
import com.huly.designsystem.HulyButton
import com.huly.designsystem.ScreenHeader
import com.huly.designsystem.SectionHeader

private fun Context.openSettings(intent: Intent) {
    runCatching { startActivity(intent) }
}

private fun Context.packageUri() = Uri.parse("package:$packageName")

/** The real permission state. Turning single kinds on and off is Android's own screen. */
@Composable
fun NotificationScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(true) }
    var exact by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        exact = Build.VERSION.SDK_INT < 31 ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        onPauseOrDispose {}
    }
    val c = Huly.colors

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Notifikasi", onBack = onBack)
        SectionHeader("Izin notifikasi")
        Text(
            if (allowed) "Diizinkan" else "Belum diizinkan. Pengingat tidak akan muncul.",
            color = if (allowed) c.textPrimary else c.warning, style = MaterialTheme.typography.bodyLarge,
        )
        HulyButton(
            "Atur jenis notifikasi",
            {
                context.openSettings(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            },
            Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY,
        )
        SectionHeader("Alarm tepat waktu")
        Text(
            if (exact) "Diizinkan" else "Belum diizinkan. Pengingat bisa terlambat beberapa menit.",
            color = if (exact) c.textPrimary else c.warning, style = MaterialTheme.typography.bodyLarge,
        )
        if (!exact && Build.VERSION.SDK_INT >= 31) {
            HulyButton(
                "Izinkan",
                { context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, context.packageUri())) },
                Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY,
            )
        }
    }
}
