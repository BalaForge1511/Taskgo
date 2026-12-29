package com.taskgo.app

import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.data?.lastPathSegment?.toLongOrNull() ?: return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { handle(c, id, i.action) } finally { result.finish() }
        }
    }

    private suspend fun handle(c: Context, id: Long, action: String?) {
        val t = Db.get(c).tasks().get(id) ?: return
        val manager = NotificationManagerCompat.from(c)
        when (action) {
            "SNOOZE" -> {
                manager.cancel(id.toInt())
                ReminderScheduler.save(c,
                    t.copy(snooze = LocalDateTime.now().plusMinutes(10).format(KEY)))
            }
            "DONE" -> {
                manager.cancel(id.toInt())
                if (t.repeat == 0) ReminderScheduler.save(c, t.copy(done = true))
            }
            "CALL" -> ring(c, t)
            else -> fire(c, t, manager)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fire(c: Context, t: Task, manager: NotificationManagerCompat) {
        val now = LocalDateTime.now()
        if (t.done || t.next == t.notified) return
        if (t.next > now.format(KEY)) return ReminderScheduler.schedule(c, t)
        if (!manager.areNotificationsEnabled()) return

        c.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("reminders", "Reminders", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        manager.notify(t.id.toInt(), NotificationCompat.Builder(c, "reminders")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(t.title)
            .setContentText(t.notes.ifBlank { "Reminder" })
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(0, "Snooze 10 min", ReminderScheduler.intent(c, t.id, "SNOOZE"))
            .addAction(0, "Done", ReminderScheduler.intent(c, t.id, "DONE"))
            .build())

        var due = t.due
        if (t.repeat != 0) {
            val start = LocalDateTime.parse(t.due, KEY)
            var next = start
            var n = 0L
            while (!next.isAfter(now)) {
                n++
                next = if (t.repeat == -1) start.plusMonths(n) else start.plusDays(n * t.repeat)
            }
            due = next.format(KEY)
        }
        ReminderScheduler.save(c, t.copy(due = due, notified = t.next,
            snooze = if (t.repeat == 0) t.snooze else ""))
    }

    @SuppressLint("MissingPermission")
    private suspend fun ring(c: Context, t: Task) {
        val now = System.currentTimeMillis()
        val every = c.store.data.first()[everyKey(t.priority)] ?: defaultEvery(t.priority)
        if (t.done || t.repeat != 0 || every == 0) return
        val log = c.getSharedPreferences("calls", Context.MODE_PRIVATE)
        if (millis(t.next) > now || now - log.getLong("any", 0) < 60_000)
            return ReminderScheduler.schedule(c, t)
        if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return

        // Try again later if you're on a call
        if (c.getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL) {
            ReminderScheduler.set(c, now + 300_000, ReminderScheduler.intent(c, t.id, "CALL"))
            return
        }

        val channel = NotificationChannel("calls", "Overdue task calls",
            NotificationManager.IMPORTANCE_HIGH)
        channel.setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build())
        channel.enableVibration(true)
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        fun screen(action: String) = Intent(c, CallActivity::class.java).setAction(action)
            .setData(Uri.parse("taskgo://call/${t.id}"))
            .putExtra("title", t.title)
        fun pending(action: String) = PendingIntent.getActivity(c, 0, screen(action),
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
        NotificationManagerCompat.from(c)
            .notify(ReminderWorker.CALL_ID + t.id.toInt(), notification)
        if (Settings.canDrawOverlays(c))
            c.startActivity(screen("SHOW").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

        log.edit().putLong("${t.id}", now).putLong("any", now).apply()
        ReminderScheduler.schedule(c, t)
    }
}
