package com.taskgo.app

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    fun intent(c: Context, id: Long, action: String): PendingIntent = PendingIntent.getBroadcast(
        c, 0,
        Intent(c, ReminderReceiver::class.java).setAction(action)
            .setData(Uri.parse("taskgo://task/$id")),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    @SuppressLint("MissingPermission", "ScheduleExactAlarm")
    fun schedule(c: Context, t: Task) {
        val alarms = c.getSystemService(AlarmManager::class.java)
        val pending = intent(c, t.id, "FIRE")
        alarms.cancel(pending)
        if (t.done || t.next == t.notified) return
        val time = LocalDateTime.parse(t.next, KEY).atZone(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        // A missed reminder fires right away
        val at = maxOf(time, System.currentTimeMillis() + 1000)
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms())
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    suspend fun save(c: Context, t: Task) {
        val newId = Db.get(c).tasks().save(t)
        schedule(c, if (t.id == 0L) t.copy(id = newId) else t)
    }

    suspend fun delete(c: Context, t: Task) {
        schedule(c, t.copy(done = true))
        c.getSystemService(android.app.NotificationManager::class.java).cancel(t.id.toInt())
        Db.get(c).tasks().delete(t)
    }

    suspend fun syncAll(c: Context) = Db.get(c).tasks().list().forEach { schedule(c, it) }
}
