package com.taskgo.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun Message(title: String, text: String, button: String? = null, onClick: () -> Unit = {}) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(text, textAlign = TextAlign.Center)
        if (button != null) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onClick) { Text(button) }
        }
    }
}

@Composable
fun Home(open: (String) -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("TASKGO", style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary)
        listOf("Today", "Upcoming", "Overdue", "Completed", "Total").forEach {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp)) {
                    Text(it, Modifier.weight(1f))
                    Text("0")
                }
            }
        }
        LinearProgressIndicator(progress = { 0f }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { open("Upcoming") }) { Text("Upcoming") }
            OutlinedButton(onClick = { open("Completed") }) { Text("Completed") }
        }
    }
}
