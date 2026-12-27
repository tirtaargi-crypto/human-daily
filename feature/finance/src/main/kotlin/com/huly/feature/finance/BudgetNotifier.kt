package com.huly.feature.finance

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.huly.core.BudgetLevel
import com.huly.core.formatRupiah
import com.huly.designsystem.R

internal object BudgetNotifier {
    private const val CHANNEL = "budget"

    fun notify(context: Context, category: String, level: BudgetLevel, spent: Long, limit: Long) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Pengingat anggaran", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val title = if (level == BudgetLevel.OVER) "Anggaran $category terlampaui" else "Anggaran $category hampir habis"
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_wallet)
            .setContentTitle(title)
            .setContentText("${formatRupiah(spent)} dari ${formatRupiah(limit)}")
            .setAutoCancel(true)
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            builder.setContentIntent(PendingIntent.getActivity(context, 3, it, PendingIntent.FLAG_IMMUTABLE))
        }
        try {
            manager.notify(category, 0, builder.build())
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the call.
        }
    }
}
