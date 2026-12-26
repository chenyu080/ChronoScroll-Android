package com.chronoscroll.app

import android.app.Application
import com.chronoscroll.app.data.notification.ChronoNotificationManager
import com.chronoscroll.app.data.scheduler.MidnightRolloverScheduler

class ChronoScrollApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ChronoNotificationManager.ensureChannel(this)
        MidnightRolloverScheduler.scheduleNextMidnightAlarm(this)
        MidnightRolloverScheduler.schedulePeriodicFallbackWorker(this)
    }
}
