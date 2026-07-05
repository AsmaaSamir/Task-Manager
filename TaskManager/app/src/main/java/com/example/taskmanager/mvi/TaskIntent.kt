package com.example.taskmanager.mvi

abstract class TaskIntent

data class AddTask(val title: String, val description: String, val priority: Int) : TaskIntent()
data class DeleteTask(val taskId: Int) : TaskIntent()
data class ToggleTask(val taskId: Int) : TaskIntent()

object UpdatePriority : TaskIntent()
