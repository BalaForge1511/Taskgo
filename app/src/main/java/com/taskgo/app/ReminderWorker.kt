package com.taskgo.app

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.work.*
import java.util.concurrent.TimeUnit

// Minutes between calls for Low, Medium, High. 0 means off.
fun defaultEvery(priority: Int) = listOf(0, 180, 30)[priority]
fun everyKey(priority: Int) = intPreferencesKey("every$priority")

class ReminderWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        ReminderScheduler.syncAll(applicationContext)
        return Result.success()
    }
    companion object {
        const val CALL_ID = 1_000_000
        fun start(c: Context) = WorkManager.getInstance(c).enqueueUniquePeriodicWork(
            "reminders", ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES).build())
    }
}
