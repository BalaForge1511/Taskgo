package com.taskgo.app

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun App() {
        val dao = remember { Db.get(this).tasks() }
        val scope = rememberCoroutineScope()
        val prefs = remember { store.data }.collectAsState(null).value
        val tasks = remember { dao.all() }.collectAsState(null).value
        val themeKey = stringPreferencesKey("theme")
        val h24Key = booleanPreferencesKey("h24")
        val seenKey = booleanPreferencesKey("seen")
        val theme = prefs?.get(themeKey) ?: "Dark"
        val h24 = prefs?.get(h24Key) ?: false
        val dark = theme == "Dark" || (theme == "System" && isSystemInDarkTheme())
        var screen by rememberSaveable { mutableStateOf("Splash") }
        var editId by rememberSaveable { mutableStateOf(0L) }
        var splashDone by rememberSaveable { mutableStateOf(false) }
        val currentTasks by rememberUpdatedState(tasks)
        val currentH24 by rememberUpdatedState(h24)
        val currentTheme by rememberUpdatedState(theme)

        LaunchedEffect(dark) {
            val bars = SystemBarStyle.auto(AColor.TRANSPARENT, AColor.TRANSPARENT) { dark }
            enableEdgeToEdge(bars, bars)
        }
        LaunchedEffect(Unit) { delay(900); splashDone = true }
        LaunchedEffect(Unit) { while (true) { delay(30_000); tick++ } }
        LaunchedEffect(splashDone, prefs, tasks) {
            if (screen == "Splash" && splashDone && prefs != null && tasks != null)
                screen = if (prefs[seenKey] == true) "Home" else "Welcome"
        }
        BackHandler(screen !in listOf("Splash", "Welcome", "Home")) { screen = "Home" }

        val colors = if (dark) darkColorScheme(
            primary = Color(0xFF9D7CFF), background = Color(0xFF0D1026),
            surface = Color(0xFF0D1026), surfaceContainer = Color(0xFF171B3A))
        else lightColorScheme(primary = Color(0xFF5B3FD1))
        val bars = screen !in listOf("Splash", "Welcome", "Edit")

        MaterialTheme(colors) {
            Scaffold(
                bottomBar = {
                    AnimatedVisibility(bars, enter = slideInVertically { it },
                        exit = slideOutVertically { it }) {
                        NavigationBar {
                            listOf("Home" to Icons.Default.Home, "Tasks" to Icons.Default.List,
                                "Calendar" to Icons.Default.DateRange,
                                "Settings" to Icons.Default.Settings
                            ).forEach { (name, icon) ->
                                NavigationBarItem(screen == name, { screen = name },
                                    { Icon(icon, name) }, label = { Text(name) })
                            }
                        }
                    }
                },
                floatingActionButton = {
                    AnimatedVisibility(screen == "Home" || screen == "Tasks",
                        enter = scaleIn(), exit = scaleOut()) {
                        FloatingActionButton({ editId = 0; screen = "Edit" }) {
                            Icon(Icons.Default.Add, "Add task")
                        }
                    }
                }
            ) { padding ->
                AnimatedContent(
                    screen,
                    Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize(),
                    transitionSpec = {
                        val move = spring<androidx.compose.ui.unit.IntOffset>(
                            stiffness = Spring.StiffnessMediumLow)
                        (fadeIn() + slideInHorizontally(move) { it / 8 }) togetherWith
                            (fadeOut() + slideOutHorizontally(move) { -it / 8 })
                    },
                    label = "screens"
                ) { page ->
                    val list = tasks.orEmpty()
                    val edit = { t: Task -> editId = t.id; screen = "Edit" }
                    val toggle = { t: Task ->
                        scope.launch { dao.save(t.copy(done = !t.done)) }; Unit
                    }
                    key(tick) {
                        when (page) {
                            "Splash" -> Message("TASKGO", "Your Tasks. Your Time. Your Control.")
                            "Welcome" -> Message("Welcome", "Plan your tasks your way.",
                                "Get started") {
                                scope.launch { store.edit { it[seenKey] = true } }
                                screen = "Home"
                            }
                            "Home" -> Home(list) { screen = it }
                            "Tasks", "Upcoming", "Completed" ->
                                TaskList(page, list, h24, edit, toggle)
                            "Calendar" -> Column(Modifier.verticalScroll(rememberScrollState())) {
                                DatePicker(rememberDatePickerState())
                            }
                            "Settings" -> SettingsScreen(theme, h24,
                                { v -> scope.launch { store.edit { it[themeKey] = v } } },
                                { v -> scope.launch { store.edit { it[h24Key] = v } } })
                        }
                    }
                    if (page == "Edit" && tasks != null) EditScreen(
                        list.find { it.id == editId }, h24,
                        save = { scope.launch { dao.save(it) }; screen = "Tasks" },
                        delete = { scope.launch { dao.delete(it) }; screen = "Tasks" },
                        back = { screen = "Tasks" })
                }
            }
        }
    }
}
