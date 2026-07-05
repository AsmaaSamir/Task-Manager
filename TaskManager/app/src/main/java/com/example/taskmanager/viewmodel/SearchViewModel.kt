package com.example.taskmanager.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskmanager.data.Task
import com.example.taskmanager.data.TaskRepository
import com.example.taskmanager.domain.SearchTasksUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val results: List<Task> = emptyList(),
    val query: String = "",
    val isEmpty: Boolean = false
)

class SearchViewModel : ViewModel() {

    private val repository = TaskRepository.getInstance()

    // BUG #37: `stateIn` with `SharingStarted.Eagerly` — never stops collecting.
    // Eagerly starts the upstream flow immediately and keeps it active for the
    // entire lifetime of the ViewModel, even when zero subscribers are active
    // (e.g. the screen is off-screen or the app is backgrounded).
    // Fix: use `SharingStarted.WhileSubscribed(5_000)` so the upstream is cancelled
    // 5 s after the last subscriber disappears, and restarted when one returns.
    private val allTasks: StateFlow<List<Task>> = MutableStateFlow<List<Task>>(emptyList())
        .also { flow ->
            viewModelScope.launch {
                // Simulated initial load — in a real app this would be repository.observeTasks()
                flow.value = repository.getTasks()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,   // ← never pauses
            initialValue = emptyList()
        )

    // BUG #38: SearchTasksUseCase constructed with a snapshot list, not a live flow.
    // `allTasks.value` is read at construction time (before the coroutine in `also`
    // has even run), so the use case always receives an empty list.
    // Any search will always return zero results regardless of what is loaded.
    // Fix: pass a Flow<List<Task>> into the use case and combine it inside.
    private val searchUseCase = SearchTasksUseCase(allTasks.value)

    // BUG #39: `catch` operator swallows exceptions silently.
    // If `searchUseCase.results` throws, `catch` emits an empty list and the error
    // disappears. The user sees "no results" instead of an error message.
    // Fix: catch the exception, set an error state, and let the UI display it.
    val uiState: StateFlow<SearchUiState> = searchUseCase.results
        .catch { emit(emptyList()) }
        .map { tasks ->
            SearchUiState(
                results = tasks,
                query = searchUseCase.query.value,
                // BUG #40: `isEmpty` flag is redundant and can go out of sync.
                // It's set to `results.isEmpty()` here, but the UI could also just
                // check `results.isEmpty()` directly. Having a separate boolean means
                // future engineers may update one but forget the other.
                isEmpty = tasks.isEmpty()
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,   // same bug as #37
            initialValue = SearchUiState()
        )

    fun onQueryChanged(query: String) {
        // BUG #41: Direct `viewModelScope.launch` for updating a StateFlow value.
        // `searchUseCase.query` is a `MutableStateFlow` — assigning `.value` is
        // thread-safe and instant; no coroutine is needed. Wrapping it in `launch`
        // adds unnecessary scheduling overhead and means the query update is
        // deferred to the next coroutine dispatch cycle, introducing a subtle lag
        // (visible as a brief flash of stale results on fast typing).
        viewModelScope.launch {
            searchUseCase.query.value = query
        }
    }
}
