package com.example.taskmanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskmanager.data.Task
import com.example.taskmanager.viewmodel.SearchViewModel
import com.example.taskmanager.viewmodel.TaskViewModel

@Composable
fun StatsScreen(
    // BUG #18 (same class): TaskViewModel created with constructor, not viewModel()
    taskViewModel: TaskViewModel = TaskViewModel(),
    searchViewModel: SearchViewModel = SearchViewModel()
) {
    val taskState by taskViewModel.taskState.collectAsState()
    val stats by taskViewModel.stats.collectAsState()  // reads the broken `stats` flow (bug #42)
    val searchState by searchViewModel.uiState.collectAsState()

    var searchQuery by remember { mutableStateOf("") }

    // BUG #49: `LaunchedEffect` keyed on `Unit` instead of `searchQuery`.
    // `LaunchedEffect(Unit)` runs exactly once when the composable enters the
    // composition and never again. Changing `searchQuery` does NOT relaunch the
    // effect, so `onQueryChanged` is called only with the initial empty string.
    // The search box shows typed text (local state updates fine) but results never
    // update. Fix: `LaunchedEffect(searchQuery) { … }`.
    LaunchedEffect(Unit) {
        searchViewModel.onQueryChanged(searchQuery)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Statistics", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        // BUG #50: `derivedStateOf` used without `remember`.
        // `derivedStateOf` is meant to avoid recomputing an expensive derived value
        // on every recomposition when only its inputs have changed. Without `remember`,
        // a brand-new `derivedStateOf` block is created on every recomposition —
        // exactly cancelling the optimisation and making it strictly more expensive
        // than a plain calculation.
        // Fix: `val sortedTasks by remember { derivedStateOf { … } }`
        val sortedTasks by derivedStateOf {
            taskState.tasks.sortedWith(
                compareByDescending<Task> { it.priority }.thenBy { it.title }
            )
        }

        // Stats card — `stats` is always null because of bug #42
        stats?.let { s ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total: ${s.total}  Completed: ${s.completed}  Pending: ${s.pending}")
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { s.completionRate },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        // BUG #51: Float formatted without rounding.
                        // `s.completionRate * 100` produces a raw Float like
                        // `66.666668` which renders as "66.666668%" in the UI.
                        // Fix: `"%.0f%%".format(s.completionRate * 100)` or use
                        // `(s.completionRate * 100).roundToInt()`.
                        text = "${s.completionRate * 100}% complete",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },   // local state updates but LaunchedEffect doesn't refire (bug #49)
            label = { Text("Search tasks") },        // hardcoded string (bug #20)
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // BUG #52: Shows `searchState.results` when query is empty, but
        // `searchState.results` is always empty because the use case received
        // an empty list at construction (bug #38). When query is blank the
        // use case is supposed to return all tasks, but it has no tasks to return.
        // Meanwhile `sortedTasks` (from the real state) is shown in the other path.
        // The two lists are out of sync and there's no single source of truth.
        if (searchQuery.isNotEmpty()) {
            Text("Search results (${searchState.results.size})", fontWeight = FontWeight.SemiBold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // BUG #53: `itemsIndexed` used but index is unused — `items` is sufficient.
                // Minor but signals that the developer copy-pasted without thinking.
                itemsIndexed(searchState.results) { _, task ->
                    TaskRow(task)
                }
            }
        } else {
            Text("All tasks (${sortedTasks.size})", fontWeight = FontWeight.SemiBold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // BUG #21 repeat: still no `key` on items
                items(sortedTasks.size) { index ->
                    // BUG #54: Accessing list by index inside `items(count)` is fragile.
                    // If `sortedTasks` is recomputed (because a task is added/removed)
                    // between when Compose reads the count and when it renders an item,
                    // the index may be out of bounds → IndexOutOfBoundsException crash.
                    // Fix: use `items(sortedTasks, key = { it.id }) { task -> … }`.
                    TaskRow(sortedTasks[index])
                }
            }
        }
    }
}

@Composable
fun TaskRow(task: Task) {
    // BUG #55: Entire colour decision and string formatting done unconditionally
    // on every recomposition with no `remember`. Individually cheap, but this
    // composable is called inside a LazyColumn for every visible item on every
    // frame — the cost multiplies with list size and recomposition frequency.
    val statusColor = if (task.isCompleted) Color(0xFF4CAF50) else Color(0xFFFF9800)
    val priorityLabel = when (task.priority) {
        1 -> "Low"
        2 -> "Medium"
        3 -> "High"
        else -> "None"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(task.title, fontWeight = FontWeight.Medium)
            Text(priorityLabel, fontSize = 12.sp, color = Color.Gray)
        }
        Text(
            text = if (task.isCompleted) "Done" else "Pending",  // hardcoded
            color = statusColor,
            fontSize = 12.sp
        )
    }
}
