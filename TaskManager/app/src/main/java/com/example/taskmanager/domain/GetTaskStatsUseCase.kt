package com.example.taskmanager.domain

import com.example.taskmanager.data.Task

data class TaskStats(
    val total: Int,
    val completed: Int,
    val pending: Int,
    val completionRate: Float,
    val highPriorityPending: Int,
    val pendingRate: Float
)

class GetTaskStatsUseCase {

    fun execute(tasks: List<Task>): TaskStats {
        val completed = tasks.filter { it.isCompleted }
        val pending = tasks.filter { !it.isCompleted }

        val highPriorityPending = pending.filter { task ->
            getRelatedTasks(task, tasks).any { it.priority >= 3 }
        }.size

        val completionRate = if (tasks.isEmpty()) 0f
        else completed.size.toFloat() / tasks.size.toFloat()

        return TaskStats(
            total = tasks.size,
            completed = completed.size,
            pending = pending.size,
            completionRate = completionRate,
            highPriorityPending = highPriorityPending,
            pendingRate = 1f - completionRate
        )
    }

    private fun getRelatedTasks(task: Task, allTasks: List<Task>): List<Task> {
        // Scans entire list for every caller
        return allTasks.filter { it.priority == task.priority && it.id != task.id }
    }
}
