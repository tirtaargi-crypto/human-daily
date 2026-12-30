package com.huly.feature.learning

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
import com.huly.core.Phase
import com.huly.designsystem.R
import com.huly.domain.PomodoroRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val ACTION_PHASE_END = "com.huly.POMODORO_END"
private const val CHANNEL = "focus"

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PomodoroEntryPoint {
    fun pomodoro(): PomodoroRepository
}

object PomodoroAlarm {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /**
     * Ends an elapsed phase, announces it, and sets or clears the alarm to match the timer.
     * Call after any change to the timer.
     */
    fun refresh(context: Context, done: () -> Unit = {}) {
        val app = context.applicationContext
        scope.launch {
            try {
                mutex.withLock { tick(app) }
            } catch (e: Exception) {
                // A timer problem must never take the app down; the next refresh tries again.
            } finally {
                done()
            }
        }
    }

    private suspend fun tick(context: Context) {
        val timer = EntryPointAccessors.fromApplication(context, PomodoroEntryPoint::class.java).pomodoro()
        timer.completeDue(System.currentTimeMillis())?.let { announce(context, it) }

        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = PendingIntent.getBroadcast(
            context, 20,
            Intent(context, PomodoroReceiver::class.java).setAction(ACTION_PHASE_END),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.cancel(pending)
        val at = timer.state.value.endsAt ?: return
        if (canScheduleExact(context)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    private fun announce(context: Context, ended: Phase) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Timer fokus", NotificationManager.IMPORTANCE_HIGH),
        )
        val focus = ended == Phase.FOCUS
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(if (focus) "Fokus selesai" else "Istirahat selesai")
            .setContentText(if (focus) "Waktunya istirahat." else "Siap fokus lagi?")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            builder.setContentIntent(PendingIntent.getActivity(context, 21, it, PendingIntent.FLAG_IMMUTABLE))
        }
        try {
            manager.notify("focus", 1, builder.build())
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the call.
        }
    }
}

class PomodoroReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        PomodoroAlarm.refresh(context) { result.finish() }
    }
}
