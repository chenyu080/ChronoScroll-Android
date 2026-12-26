package com.chronoscroll.app.data.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.chronoscroll.app.ChronoScrollApplication
import com.chronoscroll.app.data.notification.ChronoNotificationManager
import com.chronoscroll.app.domain.usecase.TimerAutoFlowProcessor
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import com.chronoscroll.app.widget.receiver.MidnightRolloverReceiver
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object MidnightRolloverScheduler {

    const val ACTION_MIDNIGHT_ROLLOVER = "com.chronoscroll.app.ACTION_MIDNIGHT_ROLLOVER"
    private const val REQUEST_CODE_MIDNIGHT = 10_001
    private const val UNIQUE_FALLBACK_WORK = "chronoscroll_midnight_fallback"

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleNextMidnightAlarm(context: Context) {
        val appContext = context.applicationContext
        val am = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appContext, MidnightRolloverReceiver::class.java).apply {
            action = ACTION_MIDNIGHT_ROLLOVER
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_MIDNIGHT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextMidnightMillis = LocalDate.now()
            .plusDays(1)
            .atTime(0, 0, 1)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        runCatching {
            if (canScheduleExactAlarms(appContext)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnightMillis, pending)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMidnightMillis, pending)
            }
        }
    }

    fun schedulePeriodicFallbackWorker(context: Context) {
        val request = PeriodicWorkRequestBuilder<MidnightFallbackWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_FALLBACK_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Full rollover pipeline invoked on 00:00:01 alarm, boot/time/timezone change, or WorkManager fallback.
     */
    suspend fun runRolloverPipeline(context: Context) {
        val app = context.applicationContext as? ChronoScrollApplication ?: return
        val today = LocalDate.now()
        val active = app.container.timerRepository.getActiveTimersOnce()
        active.forEach { timer ->
            val rolled = TimerAutoFlowProcessor.applyRecurrenceIfNeeded(timer, today)
            if (rolled.targetDate != timer.targetDate) {
                app.container.timerRepository.updateTimer(rolled)
            }
        }
        WidgetUpdateHelper.refreshAllWidgets(context)
        ChronoNotificationManager.evaluateAndNotifyAll(context)
        scheduleNextMidnightAlarm(context)
    }
}
