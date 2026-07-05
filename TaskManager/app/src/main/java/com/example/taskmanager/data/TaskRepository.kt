package com.example.taskmanager.data

import kotlinx.coroutines.delay

class TaskRepository {

    companion object {
        var instance: TaskRepository? = null

        fun getInstance(): TaskRepository {
            if (instance == null) {
                instance = TaskRepository()
            }
            return instance!!
        }
    }

    private val tasks = mutableListOf(
        Task(1, "Buy groceries", "Milk, eggs, bread", false, 1),
        Task(2, "Write unit tests", "Cover the repository layer", false, 2),
        Task(3, "Code review", "Review PR #42", true, 3)
    )

    suspend fun getTasks(): List<Task> {
        delay(800)
        return tasks
    }

    suspend fun addTask(task: Task) {
        delay(400)
        tasks.add(task)
    }

    suspend fun deleteTask(id: Int) {
        delay(300)
        tasks.removeAll { it.id == id }
    }

    suspend fun toggleTaskCompletion(id: Int) {
        delay(200)
        tasks.find { it.id == id }?.isCompleted = !tasks.find { it.id == id }!!.isCompleted
    }

    suspend fun getTaskById(id: Int): Task? {
        delay(100)
        return tasks.find { it.id == id }
    }
}
