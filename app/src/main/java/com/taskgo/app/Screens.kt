package com.taskgo.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@Composable
fun Message(
    title: String,
    text: String,
    button: String? = null,
    onClick: () -> Unit = {}
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally
    ) {
        if (title == "TASKGO") TGLogo(Modifier.size(140.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text(text, textAlign = TextAlign.Center)
        if (button != null) {
            Button(onClick, Modifier.padding(top = 24.dp)) { Text(button) }
        }
    }
}

@Composable
fun rememberNow(): String {
    var now by remember { mutableStateOf(LocalDateTime.now().format(KEY)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = LocalDateTime.now().format(KEY)
        }
    }
    return now
}

@Composable
fun Home(tasks: List<Task>, open: (String) -> Unit) {
    val now = rememberNow()
    val done = tasks.count { it.done }
    val progress by animateFloatAsState(
        if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size, label = "progress")
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("TASKGO", style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary)
        listOf(
            "Today" to tasks.count { !it.done && it.due.take(10) == now.take(10) },
            "Upcoming" to tasks.count { !it.done && it.due > now },
            "Overdue" to tasks.count { !it.done && it.due <= now },
            "Completed" to done,
            "Total" to tasks.size
        ).forEach { (name, count) ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp)) {
                    Text(name, Modifier.weight(1f))
                    Text("$count")
                }
            }
        }
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton({ open("Upcoming") }) { Text("Upcoming") }
            OutlinedButton({ open("Completed") }) { Text("Completed") }
        }
    }
}

@Composable
fun TaskList(
    mode: String,
    tasks: List<Task>,
    h24: Boolean,
    edit: (Task) -> Unit,
    toggle: (Task) -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf("Date") }
    var filter by rememberSaveable { mutableStateOf(-1) }
    val now = rememberNow()
    val list = tasks.filter {
        (mode != "Upcoming" || (!it.done && it.due > now)) &&
        (mode != "Completed" || it.done) &&
        (filter == -1 || it.priority == filter) &&
        (it.title.contains(search, true) || it.category.contains(search, true))
    }.sortedWith(when (sort) {
        "Priority" -> compareByDescending<Task> { it.priority }
        "Newest" -> compareByDescending<Task> { it.created }
        else -> compareBy<Task> { it.due }
    })

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
            label = { Text("Search title or category") })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Date", "Priority", "Newest").forEach {
                FilterChip(sort == it, { sort = it }, { Text(it) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Low", "Medium", "High").forEachIndexed { i, name ->
                FilterChip(filter == i - 1, { filter = i - 1 }, { Text(name) })
            }
        }
        if (list.isEmpty()) Message("Nothing here", "No matching tasks.")
        else LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            items(list, key = { it.id }) { task ->
                Card({ edit(task) }, Modifier.fillMaxWidth().animateItem()) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(task.done, { toggle(task) })
                        Column {
                            Text(task.title, style = MaterialTheme.typography.titleMedium)
                            Text(task.show(h24) + " · " + task.category)
                            if (!task.done && task.due <= now)
                                Text("Overdue", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
