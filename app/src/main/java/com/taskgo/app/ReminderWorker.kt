package com.taskgo.app

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.work.*
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

// Minutes between calls for Low, Medium, High. 0 means off.
fun defaultEvery(priority: Int) = listOf(0, 180, 30)[priority]
fun everyKey(priority: Int) = intPreferencesKey("every$priority")

class ReminderWorker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        ReminderScheduler.syncAll(c)
        if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return Result.success()
        // Don't interrupt a real or internet call
        val audio = c.getSystemService(AudioManager::class.java)
        if (audio.mode != AudioManager.MODE_NORMAL) return Result.success()

        val prefs = c.store.data.first()
        val log = c.getSharedPreferences("calls", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()

        val task = Db.get(c).tasks().list()
            .filter { !it.done && it.repeat == 0 }
            .sortedByDescending { it.priority }
            .firstOrNull {
                val every = prefs[everyKey(it.priority)] ?: defaultEvery(it.priority)
                val due = LocalDateTime.parse(it.next, KEY).atZone(ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
                val since = maxOf(due, log.getLong("${it.id}", 0))
                every > 0 && now - since >= every * 60_000L
            } ?: return Result.success()

        call(c, task)
        log.edit().putLong("${task.id}", now).apply()
        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private fun call(c: Context, t: Task) {
        val manager = c.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel("calls", "Overdue task calls",
            NotificationManager.IMPORTANCE_HIGH)
        channel.setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build())
        channel.enableVibration(true)
        manager.createNotificationChannel(channel)

        fun intent(action: String) = Intent(c, CallActivity::class.java).setAction(action)
            .setData(Uri.parse("taskgo://call/${t.id}"))
            .putExtra("title", t.title)
        fun pending(action: String) = PendingIntent.getActivity(c, 0, intent(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(c, "calls")
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("TaskGo reminder call")
            .setContentText("Overdue: ${t.title}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pending("SHOW"))
            .setFullScreenIntent(pending("SHOW"), true)
            .addAction(0, "Answer", pending("ANSWER"))
            .addAction(0, "Decline", pending("DECLINE"))
            .setTimeoutAfter(30_000)
            .build()
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        NotificationManagerCompat.from(c).notify(CALL_ID + t.id.toInt(), notification)

        // Opens the call screen even while the phone is in use
        if (Settings.canDrawOverlays(c))
            c.startActivity(intent("SHOW").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    companion object {
        const val CALL_ID = 1_000_000
        fun start(c: Context) = WorkManager.getInstance(c).enqueueUniquePeriodicWork(
            "reminders", ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES).build())
    }
}
