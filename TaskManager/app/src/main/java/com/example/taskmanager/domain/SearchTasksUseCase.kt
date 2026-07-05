package com.example.taskmanager.domain

import com.example.taskmanager.data.Task
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

class SearchTasksUseCase(private val allTasks: List<Task>) {

    val query = MutableStateFlow("")

    // BUG #33: `flatMapLatest` used for a local in-memory filter.
    // `flatMapLatest` is correct when each emission triggers a new async operation
    // (e.g. a network search) and you want to cancel the previous in-flight request.
    // Here the filtering is pure and instant — there is nothing to cancel.
    // Using `flatMapLatest` adds unnecessary overhead and, more dangerously, can
    // silently DROP intermediate query values if they are emitted faster than
    // the downstream can collect (because it cancels the inner flow).
    // Fix: use `.map { query -> allTasks.filter { … } }` instead.
    val results: Flow<List<Task>> = query.flatMapLatest { q ->
        flow {
            // BUG #34: Artificial delay inside a search flow treated as "debounce".
            // This is NOT debouncing. Real debounce waits for a pause in input.
            // This delay means every keystroke waits 300 ms before producing a result,
            // AND because flatMapLatest cancels the previous, rapid typing drops
            // intermediate results — but slow typing still shows a 300 ms lag
            // for every character. Fix: apply `debounce(300)` on the query flow
            // BEFORE flatMapLatest, and remove the delay inside.
            delay(300)
            if (q.isBlank()) {
                emit(allTasks)
            } else {
                // BUG #35: Case-sensitive search with no trimming.
                // "Buy" and "buy" return different results. Leading/trailing spaces
                // from the keyboard ("buy " ) produce zero results.
                // Fix: `q.trim().lowercase()` and compare against `task.title.lowercase()`.
                emit(allTasks.filter { task ->
                    task.title.contains(q) || task.description.contains(q)
                })
            }
        }
    }

    // BUG #36: Use case holds a snapshot of `allTasks` at construction time.
    // The list is passed in and stored as a `val`. If the repository updates its
    // task list (new add, delete, toggle) the search results are stale — they
    // reflect the state from when the use case was constructed, not the current
    // truth.  Fix: accept a `Flow<List<Task>>` from the repository and combine it
    // with the query flow using `combine(taskFlow, query) { tasks, q -> … }`.
}
