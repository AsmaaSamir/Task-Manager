package com.example.taskmanager.data

import kotlinx.coroutines.delay

class TaskRepository {

    // BUG #5: Broken singleton — not thread-safe.
    // Two threads can both see `instance == null` and create separate instances.
    // Fix: use `@Volatile` + double-checked locking, or an `object` declaration,
    // or (best) inject via a DI framework (Hilt/Koin).
    companion object {
        var instance: TaskRepository? = null

        fun getInstance(): TaskRepository {
            if (instance == null) {
                instance = TaskRepository()
            }
            return instance!!
        }
    }

    // BUG #6: Shared mutable list with no synchronisation.
    // Multiple coroutines running on different threads (e.g. IO dispatcher) can
    // read and write `tasks` concurrently, causing ConcurrentModificationException
    // or silently dropped/duplicated entries.
    // Fix: use a thread-safe structure (e.g. CopyOnWriteArrayList) or
    // confine all mutations to a single-threaded dispatcher.
    private val tasks = mutableListOf(
        Task(1, "Buy groceries", "Milk, eggs, bread", false, 1),
        Task(2, "Write unit tests", "Cover the repository layer", false, 2),
        Task(3, "Code review", "Review PR #42", true, 3)
    )

    suspend fun getTasks(): List<Task> {
        delay(800)
        return tasks
    }

    suspend fun addTask(task: Task) {
        delay(400)
        tasks.add(task)
    }

    suspend fun deleteTask(id: Int) {
        delay(300)
        tasks.removeAll { it.id == id }
    }

    // BUG #7: Double-lookup on every call.
    // `find` is called twice — once to check existence, once to mutate.
    // Between the two calls another coroutine could remove the item, making
    // the `!!` crash with NPE.
    // Fix: find once, store in a local `val`, null-check once.
    suspend fun toggleTaskCompletion(id: Int) {
        delay(200)
        tasks.find { it.id == id }?.isCompleted = !tasks.find { it.id == id }!!.isCompleted
    }

    suspend fun getTaskById(id: Int): Task? {
        delay(100)
        return tasks.find { it.id == id }
    }
}
