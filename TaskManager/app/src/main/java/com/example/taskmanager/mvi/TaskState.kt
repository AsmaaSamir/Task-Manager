package com.example.taskmanager.mvi

import com.example.taskmanager.data.Task

// BUG #4: State fields are `var` and the list is MutableList.
// MVI state must be a read-only snapshot. Mutable state here means:
//  • Any code holding a reference can mutate state in-place without emitting
//    a new value through the StateFlow, so the UI never recomposes.
//  • `copy()` on a data class with a MutableList shares the same list instance,
//    so two state objects can accidentally share and corrupt each other's data.
// Fix: use `val tasks: List<Task>`.
data class TaskState(
    var tasks: MutableList<Task> = mutableListOf(),
    var isLoading: Boolean = false,
    var errorMessage: String? = null,
    var isAddingTask: Boolean = false
)
