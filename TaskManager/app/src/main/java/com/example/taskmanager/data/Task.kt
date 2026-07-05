package com.example.taskmanager.data

// BUG #1: Data class fields use `var` instead of `val`.
// In MVI the model must be immutable — mutable fields allow external mutation
// of state without going through the reducer, breaking the unidirectional flow.
data class Task(
    var id: Int,
    var title: String,
    var description: String,
    var isCompleted: Boolean = false,
    var priority: Int = 0
)
