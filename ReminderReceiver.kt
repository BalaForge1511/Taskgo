package com.taskgo.app

import android.annotation.SuppressLint
import android.app.*
import android.content.*
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.*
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
                // A repeating task already has its next date, so only dismiss it
                if (t.repeat == 0) ReminderScheduler.save(c, t.copy(done = true))
            }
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
}
