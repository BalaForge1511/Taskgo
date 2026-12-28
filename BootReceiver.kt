package com.taskgo.app

import android.content.*
import kotlinx.coroutines.*

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { ReminderScheduler.syncAll(c) } finally { result.finish() }
        }
    }
}
