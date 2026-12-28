package com.taskgo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("taskgo", MODE_PRIVATE)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF9D7CFF),
                    background = Color(0xFF0D1026),
                    surface = Color(0xFF0D1026),
                    surfaceContainer = Color(0xFF171B3A),
                    surfaceVariant = Color(0xFF20254A)
                )
            ) {
                Surface(Modifier.fillMaxSize()) {
                    App(
                        seen = prefs.getBoolean("seen", false),
                        markSeen = { prefs.edit().putBoolean("seen", true).apply() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(seen: Boolean, markSeen: () -> Unit) {
    var screen by rememberSaveable { mutableStateOf("Splash") }

    LaunchedEffect(screen) {
        if (screen == "Splash") {
            delay(1200)
            screen = if (seen) "Home" else "Welcome"
        }
    }
    BackHandler(screen !in listOf("Splash", "Welcome", "Home")) { screen = "Home" }

    when (screen) {
        "Splash" -> Message("TASKGO", "Your Tasks. Your Time. Your Control.")
        "Welcome" -> Message("Welcome", "Plan your tasks and choose when to be reminded.",
            "Get started") { markSeen(); screen = "Home" }
        else -> Scaffold(
            bottomBar = {
                NavigationBar {
                    listOf(
                        "Home" to Icons.Default.Home,
                        "Tasks" to Icons.Default.List,
                        "Calendar" to Icons.Default.DateRange,
                        "Settings" to Icons.Default.Settings
                    ).forEach { (name, icon) ->
                        NavigationBarItem(
                            selected = screen == name,
                            onClick = { screen = name },
                            icon = { Icon(icon, contentDescription = name) },
                            label = { Text(name) }
                        )
                    }
                }
            },
            floatingActionButton = {
                if (screen == "Home" || screen == "Tasks") {
                    FloatingActionButton(onClick = { screen = "Add" }) {
                        Icon(Icons.Default.Add, contentDescription = "Add task")
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (screen) {
                    "Home" -> Home { screen = it }
                    "Tasks" -> Message("All Tasks", "No tasks yet.")
                    "Calendar" -> DatePicker(state = rememberDatePickerState())
                    "Settings" -> Message("Settings", "Options arrive in Phase 5.")
                    "Add" -> Message("Add Task", "The task form arrives in Phase 3.")
                    "Upcoming" -> Message("Upcoming", "No upcoming reminders.")
                    "Completed" -> Message("Completed", "No completed tasks.")
                }
            }
        }
    }
}
