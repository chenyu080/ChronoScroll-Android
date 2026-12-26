package com.chronoscroll.app.widget.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chronoscroll.app.data.scheduler.MidnightRolloverScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MidnightRolloverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MidnightRolloverScheduler.runRolloverPipeline(context)
            } finally {
                pending.finish()
            }
        }
    }
}

class SystemClockSyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MidnightRolloverScheduler.runRolloverPipeline(context)
                MidnightRolloverScheduler.schedulePeriodicFallbackWorker(context)
            } finally {
                pending.finish()
            }
        }
    }
}
