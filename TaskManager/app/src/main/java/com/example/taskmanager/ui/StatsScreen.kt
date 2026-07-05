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
    taskViewModel: TaskViewModel = TaskViewModel(),
    searchViewModel: SearchViewModel = SearchViewModel()
) {
    val taskState by taskViewModel.taskState.collectAsState()
    val stats by taskViewModel.stats.collectAsState()
    val searchState by searchViewModel.uiState.collectAsState()

    var searchQuery by remember { mutableStateOf("") }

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

        val sortedTasks by derivedStateOf {
            taskState.tasks.sortedWith(
                compareByDescending<Task> { it.priority }.thenBy { it.title }
            )
        }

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
            onValueChange = { searchQuery = it },
            label = { Text("Search tasks") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (searchQuery.isNotEmpty()) {
            Text("Search results (${searchState.results.size})", fontWeight = FontWeight.SemiBold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(searchState.results) { _, task ->
                    TaskRow(task)
                }
            }
        } else {
            Text("All tasks (${sortedTasks.size})", fontWeight = FontWeight.SemiBold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(sortedTasks.size) { index ->
                    TaskRow(sortedTasks[index])
                }
            }
        }
    }
}

@Composable
fun TaskRow(task: Task) {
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
            text = if (task.isCompleted) "Done" else "Pending",
            color = statusColor,
            fontSize = 12.sp
        )
    }
}
