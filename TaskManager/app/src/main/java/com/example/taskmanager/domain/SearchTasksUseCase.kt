package com.example.taskmanager.domain

import com.example.taskmanager.data.Task
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

class SearchTasksUseCase(private val allTasks: List<Task>) {

    val query = MutableStateFlow("")

    val results: Flow<List<Task>> = query.flatMapLatest { q ->
        flow {
            delay(300)
            if (q.isBlank()) {
                emit(allTasks)
            } else {
                emit(allTasks.filter { task ->
                    task.title.contains(q) || task.description.contains(q)
                })
            }
        }
    }
}
