package com.example.taskmanager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskmanager.data.Task
import com.example.taskmanager.mvi.AddTask
import com.example.taskmanager.mvi.DeleteTask
import com.example.taskmanager.mvi.ToggleTask
import com.example.taskmanager.viewmodel.TaskViewModel

// BUG #18: ViewModel created with the constructor inside a Composable.
// Every recomposition triggered by parent state changes will create a new
// TaskViewModel instance, losing all state. The new VM immediately re-fetches
// data, causing infinite loops of recomposition → load → recompose.
// Fix: use `viewModel<TaskViewModel>()` from lifecycle-viewmodel-compose so
// the instance is scoped to the NavBackStackEntry / Activity.
@Composable
fun TaskScreen(viewModel: TaskViewModel = TaskViewModel()) {

    val state by viewModel.taskState.collectAsState()

    // BUG #19: Local UI state created without `remember`.
    // On every recomposition these `mutableStateOf` calls produce brand-new
    // state objects. Any text the user has typed is thrown away the moment
    // something else causes a recomposition (e.g. the loading spinner appearing).
    // Fix: wrap each in `remember { mutableStateOf(...) }`.
    var showDialog by mutableStateOf(false)
    var titleInput by mutableStateOf("")
    var descriptionInput by mutableStateOf("")
    var priorityInput by mutableStateOf("0")

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Task")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // BUG #20: Hardcoded strings throughout — none are in strings.xml.
            // This prevents localisation and makes the app inaccessible to
            // non-English speakers. All user-visible strings should use
            // `stringResource(R.string.*)`.
            Text(
                text = "My Tasks",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                // BUG #21: No `key` parameter in `items { }`.
                // Without keys Compose cannot match list items across recompositions.
                // When an item is deleted or reordered, Compose re-uses the wrong
                // slot, producing incorrect animations, wrong checked states, and
                // potential crashes with remembered child state.
                // Fix: `items(state.tasks, key = { it.id }) { task -> … }`
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.tasks) { task ->
                        TaskItem(
                            task = task,
                            onToggle = { viewModel.processIntent(ToggleTask(task.id)) },
                            onDelete = { viewModel.processIntent(DeleteTask(task.id)) }
                        )
                    }
                }
            }

            // BUG #22: Error state is stored in TaskState but never rendered.
            // If the repository throws, `errorMessage` is set but the UI only
            // checks `isLoading`. The user sees a blank list with no feedback.
        }
    }

    if (showDialog) {
        AddTaskDialog(
            titleInput = titleInput,
            descriptionInput = descriptionInput,
            priorityInput = priorityInput,
            onTitleChange = { titleInput = it },
            onDescriptionChange = { descriptionInput = it },
            onPriorityChange = { priorityInput = it },
            onDismiss = { showDialog = false },
            onConfirm = {
                // BUG #23: No input validation before dispatching the intent.
                // An empty title is allowed through; the repository will happily
                // store a Task with an empty string, and the list will show a
                // blank card. At minimum, check `titleInput.isNotBlank()`.
                viewModel.processIntent(
                    AddTask(
                        title = titleInput,
                        description = descriptionInput,
                        priority = priorityInput.toInt() // BUG #24: Unguarded toInt() call.
                        // If the user types anything non-numeric (letters, symbols,
                        // or leaves the field blank) this throws NumberFormatException
                        // and crashes. Fix: use `toIntOrNull() ?: 0`.
                    )
                )
                showDialog = false
            }
        )
    }
}

@Composable
fun TaskItem(
    task: Task,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    // BUG #25: Heavy/pure computation run on every recomposition.
    // `getPriorityColor` contains a `when` with string comparisons. While cheap
    // here, this pattern encourages doing expensive work (sorting, filtering,
    // formatting) directly in the composition phase. The result should either be
    // derived once in the ViewModel/state, or wrapped in `remember(task.priority)`.
    val priorityColor = getPriorityColor(task.priority)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(48.dp)
                    .background(priorityColor, RoundedCornerShape(3.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) Color.Gray else MaterialTheme.colorScheme.onSurface
                )
                if (task.description.isNotEmpty()) {
                    Text(
                        text = task.description,
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
            }
        }
    }
}

// BUG #26: Magic numbers with no explanation.
// 1, 2, 3 mean nothing without a comment or, better, a Priority enum.
// A new developer (or even the original author six months later) cannot tell
// which color maps to which business concept.
fun getPriorityColor(priority: Int): Color {
    return when (priority) {
        1 -> Color(0xFF4CAF50)
        2 -> Color(0xFFFF9800)
        3 -> Color(0xFFF44336)
        else -> Color.Gray
    }
}

@Composable
fun AddTaskDialog(
    titleInput: String,
    descriptionInput: String,
    priorityInput: String,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriorityChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Task") },    // hardcoded
        text = {
            Column {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = onTitleChange,
                    label = { Text("Title") },   // hardcoded
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = descriptionInput,
                    onValueChange = onDescriptionChange,
                    label = { Text("Description") },  // hardcoded
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = priorityInput,
                    onValueChange = onPriorityChange,
                    label = { Text("Priority (1-3)") },  // hardcoded
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Add")   // hardcoded
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")  // hardcoded
            }
        }
    )
}
