package com.taskgo.app

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(theme: String, h24: Boolean, setTheme: (String) -> Unit, setH24: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.store.data }.collectAsState(null).value
    var picking by rememberSaveable { mutableStateOf(-1) }
    val names = listOf("Low", "Medium", "High")
    val own = Uri.parse("package:${context.packageName}")

    fun saved(priority: Int) = prefs?.get(everyKey(priority)) ?: defaultEvery(priority)
    fun store(priority: Int, minutes: Int) {
        scope.launch {
            context.store.edit { it[everyKey(priority)] = minutes }
            ReminderScheduler.syncAll(context.applicationContext)
        }
    }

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
        names.forEachIndexed { priority, name ->
            val minutes = saved(priority)
            Text("$name: " + if (minutes == 0) "Off"
                else "every ${minutes / 60} hr ${minutes % 60} min")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ picking = priority }, enabled = prefs != null) {
                    Text("Set interval")
                }
                TextButton({ store(priority, 0) }) { Text("Turn off") }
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

        Text(
            "Made by Balaganesh and Varshini",
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }

    if (picking >= 0) {
        val start = saved(picking).coerceAtMost(23 * 60 + 59)
        val state = rememberTimePickerState(start / 60, start % 60, true)
        AlertDialog(
            onDismissRequest = { picking = -1 },
            title = { Text("${names[picking]}: hours and minutes between calls") },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        store(picking, state.hour * 60 + state.minute)
                        picking = -1
                    },
                    enabled = state.hour * 60 + state.minute > 0
                ) { Text("Save") }
            },
            dismissButton = { TextButton({ picking = -1 }) { Text("Cancel") } }
        )
    }
}
