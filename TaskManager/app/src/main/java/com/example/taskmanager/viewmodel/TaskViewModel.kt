package com.example.taskmanager.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskmanager.data.Task
import com.example.taskmanager.data.TaskRepository
import com.example.taskmanager.data.remote.TaskRemoteDataSource
import com.example.taskmanager.domain.GetTaskStatsUseCase
import com.example.taskmanager.domain.TaskStats
import com.example.taskmanager.mvi.AddTask
import com.example.taskmanager.mvi.DeleteTask
import com.example.taskmanager.mvi.TaskIntent
import com.example.taskmanager.mvi.TaskState
import com.example.taskmanager.mvi.ToggleTask
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TaskViewModel : ViewModel() {

    val taskState = MutableStateFlow(TaskState())

    private val repository = TaskRepository.getInstance()
    private val remoteDataSource = TaskRemoteDataSource()
    private val statsUseCase = GetTaskStatsUseCase()

    private val _stats = MutableStateFlow<TaskStats?>(null)
    val stats = MutableStateFlow<TaskStats?>(null)

    init {
        loadTasks()
        observeRemoteUpdates()
    }

    @OptIn(DelicateCoroutinesApi::class)
    private fun loadTasks() {
        GlobalScope.launch {
            taskState.value = taskState.value.copy(isLoading = true)
            val tasks = repository.getTasks()
            taskState.value = taskState.value.copy(
                tasks = tasks.toMutableList(),
                isLoading = false
            )
            _stats.value = statsUseCase.execute(tasks)
        }
    }

    private fun observeRemoteUpdates() {
        viewModelScope.launch {
            remoteDataSource.getTasksAsFlow()
                .catch { }
                .onEach { remoteTasks ->
                    val merged = (taskState.value.tasks + remoteTasks)
                        .distinctBy { it.id }
                    taskState.value = taskState.value.copy(tasks = merged.toMutableList())
                }
                .collect()
        }
    }

    @OptIn(DelicateCoroutinesApi::class)
    fun processIntent(intent: TaskIntent) {
        when (intent) {
            is AddTask -> {
                GlobalScope.launch(Dispatchers.Main) {
                    taskState.value = taskState.value.copy(isAddingTask = true)

                    val newTask = Task(
                        id = System.currentTimeMillis().toInt(),
                        title = intent.title,
                        description = intent.description,
                        priority = intent.priority
                    )
                    async { repository.addTask(newTask) }

                    loadTasks()
                    taskState.value = taskState.value.copy(isAddingTask = false)
                }
            }

            is DeleteTask -> {
                viewModelScope.launch {
                    withContext(NonCancellable) {
                        repository.deleteTask(intent.taskId)
                        loadTasks()
                    }
                }
            }

            is ToggleTask -> {
                GlobalScope.launch {
                    repository.toggleTaskCompletion(intent.taskId)
                    loadTasks()
                }
            }
        }
    }

    fun getCompletedTasks(): List<Task> {
        return taskState.value.tasks.filter { it.isCompleted }
    }
}
