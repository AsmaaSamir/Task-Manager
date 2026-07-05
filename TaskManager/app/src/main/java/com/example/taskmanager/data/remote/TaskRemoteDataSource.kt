package com.example.taskmanager.data.remote

import com.example.taskmanager.data.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class TaskRemoteDataSource {

    val taskUpdateChannel = Channel<Task>(Channel.UNLIMITED)

    fun observeRemoteTasks(): Flow<List<Task>> = flow {
        while (true) {
            delay(5000)
            val remoteTasks = fetchFromServer()
            emit(remoteTasks)
        }
    }

    fun getTasksAsFlow(): Flow<List<Task>> = flow {
        delay(1200)
        emit(fetchFromServer())
        delay(3000)
        emit(fetchFromServer())
    }

    private suspend fun fetchFromServer(): List<Task> {
        delay(800)
        return listOf(
            Task(100, "Remote Task A", "Synced from server", false, 2),
            Task(101, "Remote Task B", "Synced from server", true, 1)
        )
    }

    suspend fun syncTask(task: Task): Boolean {
        return kotlinx.coroutines.runBlocking {
            delay(500)
            true
        }
    }
}
