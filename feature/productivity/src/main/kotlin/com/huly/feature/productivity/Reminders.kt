package com.huly.feature.productivity

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.huly.core.Reminder
import com.huly.core.dueReminders
import com.huly.core.nextReminder
import com.huly.designsystem.R
import com.huly.domain.TaskRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val ACTION_REMINDER = "com.huly.TASK_REMINDER"
private const val CHANNEL = "tasks"

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun tasks(): TaskRepository
}

object ReminderScheduler {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /**
     * Shows reminders that are due and sets one alarm for the next. Call after any change to tasks.
     * Safe to call often: each reminder is shown once.
     */
    fun refresh(context: Context, done: () -> Unit = {}) {
        val app = context.applicationContext
        scope.launch {
            try {
                mutex.withLock { tick(app) }
            } catch (e: Exception) {
                // A reminder problem must never take the app down; the next refresh tries again.
            } finally {
                done()
            }
        }
    }

    private suspend fun tick(context: Context) {
        val tasks = EntryPointAccessors.fromApplication(context, ReminderEntryPoint::class.java).tasks().tasks.first()
        val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val until = LocalDateTime.now().plusSeconds(30)
        val checked = prefs.getString("checked", null)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
            ?: until
        // After the phone was off, only the last day is worth mentioning.
        val floor = until.minusHours(24)
        dueReminders(tasks, if (checked.isAfter(floor)) checked else floor, until).forEach { show(context, it) }
        prefs.edit().putString("checked", until.toString()).apply()

        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMINDER)
        val pending = PendingIntent.getBroadcast(
            context, 10, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.cancel(pending)
        val next = nextReminder(tasks, until) ?: return
        val at = next.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (canScheduleExact(context)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    private fun show(context: Context, reminder: Reminder) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Pengingat tugas", NotificationManager.IMPORTANCE_HIGH),
        )
        val task = reminder.occurrence.task
        val due = dayName(reminder.occurrence.day) + task.time?.let { ", " + clockText(it) }.orEmpty()
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(task.title)
            .setContentText(due)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            builder.setContentIntent(PendingIntent.getActivity(context, 11, it, PendingIntent.FLAG_IMMUTABLE))
        }
        try {
            manager.notify("task", task.id.toInt(), builder.build())
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the call.
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        ReminderScheduler.refresh(context) { result.finish() }
    }
}
