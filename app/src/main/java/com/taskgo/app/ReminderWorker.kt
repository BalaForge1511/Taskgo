package com.taskgo.app

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

class ReminderWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        ReminderScheduler.syncAll(applicationContext)
        return Result.success()
    }
    companion object {
        fun start(c: Context) = WorkManager.getInstance(c).enqueueUniquePeriodicWork(
            "reminders", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS).build())
    }
}
