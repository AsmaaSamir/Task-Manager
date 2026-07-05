package com.example.taskmanager.data

data class Task(
    var id: Int,
    var title: String,
    var description: String,
    var isCompleted: Boolean = false,
    var priority: Int = 0
)
