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

    // BUG #8: MutableStateFlow exposed publicly — UI can bypass the reducer.
    val taskState = MutableStateFlow(TaskState())

    // BUG #9: Repository and data sources hard-coded instead of injected.
    private val repository = TaskRepository.getInstance()
    private val remoteDataSource = TaskRemoteDataSource()
    private val statsUseCase = GetTaskStatsUseCase()

    // BUG #42: `_stats` backed StateFlow is private but `stats` shadows it
    // with a second MutableStateFlow instead of exposing via `asStateFlow()`.
    // The two flows are completely independent — updating `_stats` does NOT
    // update `stats`, so the UI always shows the initial empty value.
    // Fix: `val stats: StateFlow<TaskStats?> = _stats.asStateFlow()`
    private val _stats = MutableStateFlow<TaskStats?>(null)
    val stats = MutableStateFlow<TaskStats?>(null)   // ← independent copy, never updated

    init {
        // BUG #10: imperative side-effect in init instead of a LoadTasks intent
        loadTasks()
        observeRemoteUpdates()
    }

    @OptIn(DelicateCoroutinesApi::class)
    private fun loadTasks() {
        // BUG #11: GlobalScope instead of viewModelScope — coroutine outlives VM
        GlobalScope.launch {
            // BUG #12: No exception handling — crash on any repository error
            taskState.value = taskState.value.copy(isLoading = true)
            val tasks = repository.getTasks()
            taskState.value = taskState.value.copy(
                tasks = tasks.toMutableList(),
                isLoading = false
            )
            // Updates the private backing field but NOT the public `stats` (bug #42)
            _stats.value = statsUseCase.execute(tasks)
        }
    }

    // BUG #43: Remote updates collected inside viewModelScope but without
    // `distinctUntilChanged()`. Every 5-second tick re-emits the same list from
    // the server (because the fake source always returns the same data). Each
    // emission triggers a full state update and recomposition even though nothing
    // changed. On a real app this causes 60+ unnecessary recompositions per minute.
    // Fix: add `.distinctUntilChanged()` on the flow before collecting.
    private fun observeRemoteUpdates() {
        viewModelScope.launch {
            remoteDataSource.getTasksAsFlow()
                .catch { /* silently ignored — same problem as bug #39 */ }
                .onEach { remoteTasks ->
                    val merged = (taskState.value.tasks + remoteTasks)
                        // BUG #44: `distinctBy` keeps the FIRST occurrence.
                        // Remote tasks have IDs 100/101; local tasks have IDs 1-3.
                        // If the same task is edited locally and the remote returns
                        // the old version, `distinctBy` will keep whichever appeared
                        // first in the concatenated list — which is the local stale
                        // copy, silently discarding the server's update.
                        // Fix: merge by preferring the remote version (or timestamp).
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
                // BUG #13: IO work on Dispatchers.Main
                GlobalScope.launch(Dispatchers.Main) {
                    taskState.value = taskState.value.copy(isAddingTask = true)

                    // BUG #45: `async` result is never awaited.
                    // `async` starts a coroutine and returns a `Deferred`. Without
                    // calling `.await()` the result (and any exception) is silently
                    // discarded. If `addTask` throws, the exception is stored in the
                    // Deferred and never observed — it is silently swallowed.
                    // More subtly, `loadTasks()` is called immediately after, before
                    // `addTask` has finished, so the reload races the insert and often
                    // returns a list that doesn't yet contain the new task.
                    // Fix: `val result = async { repository.addTask(newTask) }; result.await()`
                    // or simply use `launch` and move `loadTasks()` inside.
                    val newTask = Task(
                        id = System.currentTimeMillis().toInt(),  // BUG #14: Int overflow
                        title = intent.title,
                        description = intent.description,
                        priority = intent.priority
                    )
                    async { repository.addTask(newTask) }   // ← Deferred never awaited

                    loadTasks()  // races the async above
                    taskState.value = taskState.value.copy(isAddingTask = false)
                }
            }

            is DeleteTask -> {
                // BUG #46: `withContext(NonCancellable)` used for the entire delete,
                // not just the cleanup step.
                // `NonCancellable` is intended for short, critical cleanup that must
                // not be interrupted (e.g. closing a file handle inside a finally block).
                // Wrapping the whole delete in it means: if the user navigates away
                // or the ViewModel is cleared, this coroutine cannot be cancelled —
                // it runs to completion even if the result will never be observed.
                // With a real network call this can hold threads open indefinitely.
                // Fix: use `viewModelScope.launch` and move the `withContext(NonCancellable)`
                // only to the tiny finally-block cleanup if needed.
                viewModelScope.launch {
                    withContext(NonCancellable) {
                        repository.deleteTask(intent.taskId)
                        loadTasks()
                    }
                }
            }

            is ToggleTask -> {
                // BUG #47: Concurrent intents can interleave and corrupt state.
                // Each `launch` runs concurrently. If the user taps "toggle" twice
                // rapidly, two coroutines race:
                //   Coroutine A: toggleTaskCompletion(id) → loadTasks()
                //   Coroutine B: toggleTaskCompletion(id) → loadTasks()
                // The toggle is applied twice (the task returns to its original state)
                // and two reloads fire, but neither is guaranteed to see the final
                // committed state.
                // Fix: process intents sequentially (e.g. via a Channel + single
                // consumer coroutine), or use `Mutex` around the critical section.
                GlobalScope.launch {
                    repository.toggleTaskCompletion(intent.taskId)
                    loadTasks()
                }
            }

            // BUG #16: UpdatePriority silently dropped (no sealed class to warn)
        }
    }

    // BUG #17: Filter logic exposed as a ViewModel function, not in state
    fun getCompletedTasks(): List<Task> {
        return taskState.value.tasks.filter { it.isCompleted }
    }

    // BUG #48: `onCleared` not overridden to close the Channel.
    // `TaskRemoteDataSource.taskUpdateChannel` is a Channel held by `remoteDataSource`.
    // When the ViewModel is cleared, the Channel is never closed. Any coroutine
    // suspended on `send` or `receive` will leak, waiting forever on a channel
    // that no longer has a consumer.
    // Fix: override `onCleared()` and call `remoteDataSource.taskUpdateChannel.close()`.
}
