package com.chronoscroll.app.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chronoscroll.app.ChronoScrollApplication
import com.chronoscroll.app.R
import com.chronoscroll.app.widget.glance.openTimerDetailIntent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ChronoNotificationManager {

    const val CHANNEL_ID = "chronoscroll_reminders"
    private const val PREFS_NAME = "chronoscroll_notified"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "时间卷轴提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "到期当天、提前天数、整百天里程碑与周年纪念提醒"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun evaluateAndNotifyAll(context: Context) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val app = context.applicationContext as? ChronoScrollApplication ?: return
        val container = app.container
        val timers = container.timerRepository.getActiveTimersOnce()
        val today = LocalDate.now()
        val nowInstant = Instant.now()
        val zoneId = ZoneId.systemDefault()
        val notifiedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val notifier = NotificationManagerCompat.from(context)

        timers.forEach { timer ->
            val calc = container.timeCalculator.calculate(timer, today, nowInstant, zoneId)
            val due = NotificationEvaluator.evaluateAlerts(timer, calc, today)
            due.forEach { alert ->
                val dedupeKey = "${timer.id}_${alert.key}"
                if (!notifiedPrefs.getBoolean(dedupeKey, false)) {
                    val intent = openTimerDetailIntent(context, timer.id)
                    val pending = PendingIntent.getActivity(
                        context,
                        dedupeKey.hashCode(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification_scroll)
                        .setContentTitle(alert.title)
                        .setContentText(alert.body)
                        .setAutoCancel(true)
                        .setContentIntent(pending)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .build()

                    runCatching {
                        notifier.notify(dedupeKey.hashCode(), notification)
                        notifiedPrefs.edit().putBoolean(dedupeKey, true).apply()
                    }
                }
            }
        }
    }
}
