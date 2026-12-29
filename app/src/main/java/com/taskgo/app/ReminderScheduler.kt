package com.taskgo.app

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.ZoneId

fun millis(text: String): Long = LocalDateTime.parse(text, KEY)
    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

object ReminderScheduler {
    fun intent(c: Context, id: Long, action: String): PendingIntent = PendingIntent.getBroadcast(
        c, 0,
        Intent(c, ReminderReceiver::class.java).setAction(action)
            .setData(Uri.parse("taskgo://task/$id")),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    @SuppressLint("MissingPermission", "ScheduleExactAlarm")
    fun set(c: Context, at: Long, pending: PendingIntent) {
        val alarms = c.getSystemService(AlarmManager::class.java)
        val time = maxOf(at, System.currentTimeMillis() + 1000)
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE)
            alarms.setAlarmClock(AlarmManager.AlarmClockInfo(time, open), pending)
        } else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
    }

    suspend fun schedule(c: Context, t: Task) {
        val alarms = c.getSystemService(AlarmManager::class.java)

        // Normal reminder
        val reminder = intent(c, t.id, "FIRE")
        alarms.cancel(reminder)
        if (!t.done && t.next != t.notified) set(c, millis(t.next), reminder)

        // Overdue call
        val call = intent(c, t.id, "CALL")
        alarms.cancel(call)
        val every = c.store.data.first()[everyKey(t.priority)] ?: defaultEvery(t.priority)
        if (t.done || t.repeat != 0 || every == 0) {
            c.getSystemService(NotificationManager::class.java)
                .cancel(ReminderWorker.CALL_ID + t.id.toInt())
            return
        }
        val log = c.getSharedPreferences("calls", Context.MODE_PRIVATE)
        val due = millis(t.next)
        val last = log.getLong("${t.id}", 0)
        val at = if (last < due) due else last + every * 60_000L
        // Keeps two calls from ringing over each other
        set(c, maxOf(at, log.getLong("any", 0) + 60_000), call)
    }

    suspend fun save(c: Context, t: Task) {
        val newId = Db.get(c).tasks().save(t)
        schedule(c, if (t.id == 0L) t.copy(id = newId) else t)
    }

    suspend fun delete(c: Context, t: Task) {
        schedule(c, t.copy(done = true))
        c.getSystemService(NotificationManager::class.java).cancel(t.id.toInt())
        Db.get(c).tasks().delete(t)
    }

    suspend fun syncAll(c: Context) {
        Db.get(c).tasks().list().forEach { schedule(c, it) }
    }
}
