package com.huly.feature.islamic

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.huly.core.Prayer
import com.huly.core.nextPrayer
import com.huly.designsystem.R
import com.huly.domain.IslamicSettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import java.time.ZonedDateTime

private const val ACTION_ADHAN = "com.huly.ADHAN"

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AdhanEntryPoint {
    fun islamicSettings(): IslamicSettingsRepository
}

object AdhanScheduler {
    const val CHANNEL = "adhan"

    private fun settings(context: Context) = EntryPointAccessors
        .fromApplication(context.applicationContext, AdhanEntryPoint::class.java)
        .islamicSettings().settings.value

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** The user can change this channel's sound in system settings, for example to an adhan file. */
    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Waktu salat", NotificationManager.IMPORTANCE_HIGH)
        channel.setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Keeps exactly one pending alarm: the next enabled prayer. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, AdhanReceiver::class.java).setAction(ACTION_ADHAN)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        alarms.cancel(PendingIntent.getBroadcast(context, 1, intent, flags))

        val settings = settings(context)
        val place = settings.place ?: return
        val zone = place.zone?.let { ZoneId.of(it) } ?: ZoneId.systemDefault()
        val next = nextPrayer(
            ZonedDateTime.now(zone).plusSeconds(30),
            place.latitude, place.longitude, settings.method, settings.hanafi, settings.adhan,
        ) ?: return

        val pending = PendingIntent.getBroadcast(context, 1, intent.putExtra("prayer", next.prayer.name), flags)
        val at = next.time.toInstant().toEpochMilli()
        if (canScheduleExact(context)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    fun notify(context: Context, prayer: Prayer) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        createChannel(context)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_prayer)
            .setContentTitle("Waktu ${prayer.label}")
            .setContentText(settings(context).place?.name.orEmpty())
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        if (open != null) {
            builder.setContentIntent(PendingIntent.getActivity(context, 2, open, PendingIntent.FLAG_IMMUTABLE))
        }
        try {
            manager.notify(prayer.ordinal, builder.build())
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the call.
        }
    }
}

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_ADHAN) {
            Prayer.entries.firstOrNull { it.name == intent.getStringExtra("prayer") }
                ?.let { AdhanScheduler.notify(context, it) }
        }
        AdhanScheduler.schedule(context)
    }
}
