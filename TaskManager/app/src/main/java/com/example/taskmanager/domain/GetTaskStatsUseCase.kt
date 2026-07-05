package com.example.taskmanager.domain

import com.example.taskmanager.data.Task

data class TaskStats(
    val total: Int,
    val completed: Int,
    val pending: Int,
    val completionRate: Float,
    val highPriorityPending: Int,
    // BUG #31: Redundant field derived from others.
    // `pendingRate` is just `1 - completionRate`. Storing both wastes memory and
    // creates a consistency hazard — if completionRate is updated but pendingRate
    // is forgotten, the two fields disagree. Derive it as a computed property or
    // calculate at the call site.
    val pendingRate: Float
)

class GetTaskStatsUseCase {

    // BUG #32: O(n²) algorithm disguised as a clean use case.
    // For each task in the list, `getRelatedTasks` iterates the entire list again
    // to find tasks with the same priority. With 1 000 tasks this is 1 000 000
    // iterations — invisible in unit tests with 3 items but catastrophic in prod.
    // Fix: group tasks by priority once with `groupBy`, then look up the group
    // in O(1).
    fun execute(tasks: List<Task>): TaskStats {
        val completed = tasks.filter { it.isCompleted }
        val pending = tasks.filter { !it.isCompleted }

        // O(n²) — called once per task, each call scans the full list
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
