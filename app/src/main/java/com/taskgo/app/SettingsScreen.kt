package com.taskgo.app

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(theme: String, h24: Boolean, setTheme: (String) -> Unit, setH24: (Boolean) -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text("Theme")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("System", "Light", "Dark").forEach {
                FilterChip(theme == it, { setTheme(it) }, { Text(it) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("24-hour time", Modifier.weight(1f))
            Switch(h24, setH24)
        }
        OutlinedButton({
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }) { Text("Phone notification settings") }
    }
}
