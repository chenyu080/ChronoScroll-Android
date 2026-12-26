package com.chronoscroll.app.data.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class MidnightFallbackWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            MidnightRolloverScheduler.runRolloverPipeline(applicationContext)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
