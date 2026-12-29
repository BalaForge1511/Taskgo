package com.taskgo.app

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(theme: String, h24: Boolean, setTheme: (String) -> Unit, setH24: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.store.data }.collectAsState(null).value
    val own = Uri.parse("package:${context.packageName}")

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("System", "Light", "Dark").forEach {
                FilterChip(theme == it, { setTheme(it) }, { Text(it) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("24-hour time", Modifier.weight(1f))
            Switch(h24, setH24)
        }

        Text("Overdue calls", style = MaterialTheme.typography.titleLarge)
        listOf("Low", "Medium", "High").forEachIndexed { priority, name ->
            val current = prefs?.get(everyKey(priority)) ?: defaultEvery(priority)
            Text("$name priority: call every")
            Row(Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Off" to 0, "15 min" to 15, "30 min" to 30, "1 hr" to 60,
                    "3 hr" to 180, "1 day" to 1440).forEach { (label, minutes) ->
                    FilterChip(current == minutes, {
                        scope.launch {
                            context.store.edit { it[everyKey(priority)] = minutes }
                            ReminderScheduler.syncAll(context.applicationContext)
                        }
                    }, { Text(label) })
                }
            }
        }

        Button({
            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, own))
        }) { Text("Display over other apps") }
        if (Build.VERSION.SDK_INT >= 34 &&
            !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()) {
            Button({
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, own))
            }) { Text("Allow full-screen calls") }
        }
        OutlinedButton({
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }) { Text("Phone notification settings") }
    }
}
