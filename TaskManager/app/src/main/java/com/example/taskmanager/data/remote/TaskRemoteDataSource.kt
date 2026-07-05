package com.example.taskmanager.data.remote

import com.example.taskmanager.data.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class TaskRemoteDataSource {

    // BUG #27: Channel created with UNLIMITED capacity and never closed.
    // A Channel with no explicit capacity defaults to RENDEZVOUS (capacity=0),
    // but here UNLIMITED is used to avoid back-pressure. Every `send` succeeds
    // immediately. If the consumer (collect side) is slow or never started, the
    // channel accumulates an unbounded queue of tasks in memory — a slow memory leak.
    // Fix: use Channel(Channel.BUFFERED) with a bounded capacity, or use a SharedFlow.
    val taskUpdateChannel = Channel<Task>(Channel.UNLIMITED)

    // BUG #28: `flow { }` builder emitting from a different coroutine context.
    // The `flow { }` builder contract requires that `emit` is called only from
    // the coroutine that originally called `collect`. Launching a new coroutine
    // inside the builder and calling `emit` from it violates this contract and
    // throws `IllegalStateException: Flow invariant is violated` at runtime.
    // Fix: use `channelFlow { }` which is designed for multi-coroutine emission.
    fun observeRemoteTasks(): Flow<List<Task>> = flow {
        while (true) {
            delay(5000)
            val remoteTasks = fetchFromServer()
            // This launch + emit pattern will crash at runtime
            // kotlinx.coroutines.launch { emit(remoteTasks) }
            emit(remoteTasks)
        }
    }

    // BUG #29: Flow missing `flowOn` — IO work runs on caller's dispatcher.
    // `fetchFromServer` simulates a network call with a delay. Without `flowOn`,
    // this runs on whatever dispatcher the collector is using (likely Main in the
    // ViewModel). Real network/disk IO on Main = ANR.
    // Fix: add `.flowOn(Dispatchers.IO)` before returning the flow.
    fun getTasksAsFlow(): Flow<List<Task>> = flow {
        delay(1200)                          // simulated network latency
        emit(fetchFromServer())
        delay(3000)
        emit(fetchFromServer())              // simulated push update
    }
    // Missing: .flowOn(Dispatchers.IO)

    private suspend fun fetchFromServer(): List<Task> {
        delay(800)
        return listOf(
            Task(100, "Remote Task A", "Synced from server", false, 2),
            Task(101, "Remote Task B", "Synced from server", true, 1)
        )
    }

    // BUG #30: `runBlocking` inside a `suspend` function.
    // `runBlocking` blocks the calling thread until the block completes.
    // Inside a suspend function, the calling thread is typically a coroutine
    // dispatcher thread (e.g., Dispatchers.IO). Blocking that thread starves
    // the thread pool and can cause deadlocks if all IO threads are blocked.
    // It also defeats structured concurrency — cancellation of the parent
    // coroutine does NOT cancel the `runBlocking` block.
    // Fix: remove `runBlocking`; the function is already `suspend`.
    suspend fun syncTask(task: Task): Boolean {
        return kotlinx.coroutines.runBlocking {
            delay(500)
            true
        }
    }
}
