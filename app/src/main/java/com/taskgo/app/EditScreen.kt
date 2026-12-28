package com.taskgo.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(task: Task?, h24: Boolean, save: (Task) -> Unit, delete: (Task) -> Unit, back: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(task?.title ?: "") }
    var notes by rememberSaveable { mutableStateOf(task?.notes ?: "") }
    var due by rememberSaveable {
        mutableStateOf(task?.due ?: LocalDateTime.now().plusHours(1).format(KEY))
    }
    var priority by rememberSaveable { mutableStateOf(task?.priority ?: 1) }
    var category by rememberSaveable { mutableStateOf(task?.category ?: "Personal") }
    var repeat by rememberSaveable { mutableStateOf(task?.repeat ?: 0) }
    var dialog by rememberSaveable { mutableStateOf("") }
    val time = LocalDateTime.parse(due, KEY)
    val sameTime = task?.due == due
    val draft = Task(
        id = task?.id ?: 0,
        title = title.trim(),
        notes = notes,
        due = due,
        priority = priority,
        category = category.trim(),
        done = task?.done ?: false,
        created = task?.created ?: System.currentTimeMillis(),
        repeat = repeat,
        snooze = if (sameTime) task?.snooze.orEmpty() else "",
        notified = if (sameTime) task?.notified.orEmpty() else ""
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = back) { Text("Cancel") }
        Text(if (task == null) "Add Task" else "Edit Task",
            style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") })
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes") })
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(),
            label = { Text("Category") })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Low", "Medium", "High").forEachIndexed { i, name ->
                FilterChip(priority == i, { priority = i }, { Text(name) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Once" to 0, "Daily" to 1, "Weekly" to 7, "Monthly" to -1).forEach { (name, v) ->
                FilterChip(repeat == v, { repeat = v }, { Text(name) })
            }
        }
        OutlinedTextField(if (repeat > 0) repeat.toString() else "",
            { repeat = it.toIntOrNull()?.coerceIn(0, 365) ?: 0 },
            label = { Text("Custom: repeat every N days") })
        OutlinedButton({ dialog = "date" }) { Text("Date and time: " + draft.show(h24)) }
        Button({ save(draft) }, Modifier.fillMaxWidth(), enabled = title.isNotBlank()) {
            Text("Save task")
        }
        if (task != null) TextButton({ dialog = "delete" }) { Text("Delete task") }
    }

    if (dialog == "date") {
        val state = rememberDatePickerState(
            time.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { dialog = "" },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let {
                        val day = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        due = day.atTime(time.toLocalTime()).format(KEY)
                    }
                    dialog = "time"
                }) { Text("Next") }
            }
        ) { DatePicker(state) }
    }
    if (dialog == "time") {
        val state = rememberTimePickerState(time.hour, time.minute, h24)
        AlertDialog(
            onDismissRequest = { dialog = "" },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton({
                    due = time.withHour(state.hour).withMinute(state.minute).format(KEY)
                    dialog = ""
                }) { Text("OK") }
            }
        )
    }
    if (dialog == "delete" && task != null) AlertDialog(
        onDismissRequest = { dialog = "" },
        title = { Text("Delete this task?") },
        confirmButton = { TextButton({ delete(task) }) { Text("Delete") } },
        dismissButton = { TextButton({ dialog = "" }) { Text("Keep") } }
    )
}
