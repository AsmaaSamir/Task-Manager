package com.example.taskmanager.mvi

import com.example.taskmanager.data.Task

data class TaskState(
    var tasks: MutableList<Task> = mutableListOf(),
    var isLoading: Boolean = false,
    var errorMessage: String? = null,
    var isAddingTask: Boolean = false
)
