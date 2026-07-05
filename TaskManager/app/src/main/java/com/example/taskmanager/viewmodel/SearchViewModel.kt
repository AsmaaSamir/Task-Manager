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

    private val allTasks: StateFlow<List<Task>> = MutableStateFlow<List<Task>>(emptyList())
        .also { flow ->
            viewModelScope.launch {
                flow.value = repository.getTasks()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private val searchUseCase = SearchTasksUseCase(allTasks.value)

    val uiState: StateFlow<SearchUiState> = searchUseCase.results
        .catch { emit(emptyList()) }
        .map { tasks ->
            SearchUiState(
                results = tasks,
                query = searchUseCase.query.value,
                isEmpty = tasks.isEmpty()
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SearchUiState()
        )

    fun onQueryChanged(query: String) {
        viewModelScope.launch {
            searchUseCase.query.value = query
        }
    }
}
