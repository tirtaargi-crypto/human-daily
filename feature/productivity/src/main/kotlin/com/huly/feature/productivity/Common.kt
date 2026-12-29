package com.huly.feature.productivity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.huly.core.Occurrence
import com.huly.core.Priority
import com.huly.core.Repeat
import com.huly.designsystem.Huly
import com.huly.designsystem.IndonesianLocale
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", IndonesianLocale)

internal fun dayName(date: LocalDate): String = date.format(dayFormat)

internal fun clockText(minutesOfDay: Int): String = "%02d.%02d".format(minutesOfDay / 60, minutesOfDay % 60)

@Composable
internal fun TaskRow(
    item: Occurrence,
    onDone: (Boolean) -> Unit,
    onOpen: () -> Unit,
    showDay: Boolean = false,
    /** False for a repeating task on a day it does not fall on. */
    tickable: Boolean = true,
    onSubtask: ((Long, Boolean) -> Unit)? = null,
) {
    val c = Huly.colors
    val task = item.task
    val done = tickable && item.done
    val details = listOfNotNull(
        task.date?.let { if (showDay) dayName(item.day) else null },
        task.time?.let { clockText(it) },
        task.priority.takeIf { it != Priority.NORMAL }?.let { "Prioritas ${it.label.lowercase()}" },
        task.repeat.takeIf { it != Repeat.NONE }?.label,
        task.subtasks.takeIf { it.isNotEmpty() }?.let { list -> "${list.count { it.done }}/${list.size} subtugas" },
    ).joinToString(" · ")

    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                done, onDone, Modifier.semantics { contentDescription = "Selesai: ${task.title}" },
                enabled = tickable,
            )
            Column(Modifier.weight(1f).clickable(onClickLabel = "Ubah tugas", onClick = onOpen).padding(8.dp)) {
                Text(
                    task.title,
                    color = if (done) c.textSecondary else c.textPrimary,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
                if (details.isNotEmpty()) {
                    Text(
                        details,
                        color = if (task.priority == Priority.HIGH && !done) c.warning else c.textSecondary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        if (onSubtask != null && !done) {
            task.subtasks.forEach { part ->
                Row(Modifier.fillMaxWidth().padding(start = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        part.done, { onSubtask(part.id, it) },
                        Modifier.semantics { contentDescription = "Selesai: ${part.title}" },
                    )
                    Text(
                        part.title,
                        color = if (part.done) c.textSecondary else c.textPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (part.done) TextDecoration.LineThrough else null,
                    )
                }
            }
        }
    }
}

private fun open(context: Context, action: String) {
    runCatching {
        context.startActivity(Intent(action, Uri.parse("package:${context.packageName}")))
    }
}

/** Explains and fixes whatever currently stops reminders from arriving on time. Empty when all is well. */
@Composable
internal fun ReminderPermissions() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(true) }
    var exact by remember { mutableStateOf(true) }
    var refused by remember { mutableStateOf(false) }
    fun check() {
        allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        exact = ReminderScheduler.canScheduleExact(context)
    }
    LifecycleResumeEffect(Unit) {
        check()
        onPauseOrDispose {}
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refused = !granted
        check()
        if (granted) ReminderScheduler.refresh(context)
    }

    if (!allowed) {
        Text(
            "Notifikasi belum diizinkan, jadi pengingat tidak akan muncul.",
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
            "Pengingat bisa terlambat beberapa menit.",
            color = Huly.colors.textSecondary, style = MaterialTheme.typography.bodySmall,
        )
        TextButton({
            if (Build.VERSION.SDK_INT >= 31) open(context, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        }) { Text("Izinkan alarm tepat waktu") }
    }
}
