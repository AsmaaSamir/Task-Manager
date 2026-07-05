# Presentation Layer Templates

---

## UiState

```kotlin
package <PACKAGE>.presentation.state

import <PACKAGE>.presentation.model.<Feature>Model

sealed class <Feature>UiState {
    data object Loading : <Feature>UiState()
    data object Empty : <Feature>UiState()
    data class Success(val data: <Feature>Model) : <Feature>UiState()
    data class Error(val errorCode: String = "") : <Feature>UiState()
}
```

> When feature has both content + API, add extra substates as needed:
> `data class HistorySuccess(val data: List<<Feature>Model>) : <Feature>UiState()`

---

## UiEvent

```kotlin
package <PACKAGE>.presentation.event

sealed class <Feature>UiEvent {
    data object LoadData : <Feature>UiEvent()
    data object Retry : <Feature>UiEvent()
    data object BackClicked : <Feature>UiEvent()
}
```

> Handles BOTH user actions AND navigation — NO separate UiEffect/SharedFlow.

---

## Presentation Model

```kotlin
package <PACKAGE>.presentation.model

data class <Feature>Model(
    val id: String,
    val title: String,
    val subtitle: String,
)
```

> This is the **content** presentation model.
> When the feature also has an API, create a **separate** `<Provided>Model` in the same package,
> AND a **separate** `<Provided>DomainToUiMapper` for it.
> Each (domain model, presentation model) pair gets its own mapper — never share one mapper across models.

---

## DomainToUiMapper

> Always created. Always add KDoc on both class and method.

```kotlin
package <PACKAGE>.presentation.mapper

import <PACKAGE>.domain.model.<Feature>
import <PACKAGE>.presentation.model.<Feature>Model
import javax.inject.Inject

/**
 * Transforms [<Feature>] domain entities into UI-ready [<Feature>Model] presentation models.
 *
 * Applies: field renaming, formatting, and display-value construction.
 */
class <Feature>DomainToUiMapper @Inject constructor() {

    /**
     * Converts a [<Feature>] domain object into a [<Feature>Model] for UI rendering.
     *
     * @param domain The source domain entity.
     * @return A mapped [<Feature>Model] with display-ready fields.
     */
    fun map(domain: <Feature>): <Feature>Model {
        return <Feature>Model(
            id = domain.id.orEmpty(),
            title = domain.name.orEmpty(),
            subtitle = domain.description.orEmpty(),
        )
    }
}
```

> If a feature has API models (e.g. `Order`, `Transaction`), create one mapper file per model:
> `OrderDomainToUiMapper.kt`, `TransactionDomainToUiMapper.kt` — each with `@Inject constructor()` and KDoc.

---

## ViewModel

```kotlin
package <PACKAGE>.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vodafone.networklayer.base.utils.onError
import com.vodafone.networklayer.base.utils.onSuccess
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import <PACKAGE>.domain.usecase.Get<Feature>UseCase
// [IF API]       import <PACKAGE>.domain.usecase.Get<Feature>HistoryUseCase
// [IF API]       import <PACKAGE>.domain.usecase.Send<Feature>UseCase
// ⚠️ CRITICAL: Import ALL API use cases — one import per API endpoint
// [IF CHAN.CFG]  import <PACKAGE>.domain.usecase.Is<Feature>EnabledUseCase
import <PACKAGE>.presentation.event.<Feature>UiEvent
import <PACKAGE>.presentation.mapper.<Feature>DomainToUiMapper
// [IF API]       import <PACKAGE>.presentation.mapper.<Provided>DomainToUiMapper
import <PACKAGE>.presentation.state.<Feature>UiState
import javax.inject.Inject

@HiltViewModel
class <Feature>ViewModel @Inject constructor(
    private val get<Feature>UseCase: Get<Feature>UseCase,
    // [IF API]       private val get<Feature>HistoryUseCase: Get<Feature>HistoryUseCase,
    // [IF API]       private val send<Feature>UseCase: Send<Feature>UseCase,
    // ⚠️ CRITICAL: Inject ALL API use cases — one parameter per API endpoint
    // [IF CHAN.CFG]  private val is<Feature>Enabled: Is<Feature>EnabledUseCase,
    private val <feature>UiMapper: <Feature>DomainToUiMapper,
    // [IF API]       private val <provided>UiMapper: <Provided>DomainToUiMapper,
) : ViewModel() {

    private val _uiState = MutableStateFlow<<Feature>UiState>(<Feature>UiState.Loading)
    val uiState: StateFlow<<Feature>UiState> = _uiState

    init {
        onUiEvent(<Feature>UiEvent.LoadData)
    }

    fun onUiEvent(event: <Feature>UiEvent) {
        when (event) {
            is <Feature>UiEvent.LoadData -> loadContentData()
            is <Feature>UiEvent.Retry -> loadContentData()
            is <Feature>UiEvent.BackClicked -> { /* handled by Screen */ }
        }
    }

    private fun loadContentData() {
        _uiState.value = <Feature>UiState.Loading
        viewModelScope.launch {
            get<Feature>UseCase.executeInBackground(Unit)
                .onSuccess { data ->
                    val content = <feature>UiMapper.map(data)
                    _uiState.value = <Feature>UiState.Success(data = content)
                }
                .onError { error ->
                    _uiState.value = <Feature>UiState.Error(
                        errorCode = error.errorCode.toString()
                    )
                }
        }
    }

    // ── [IF API] Add ONE method per API use case ──────────────────────────────
    // ⚠️ CRITICAL: Count injected API use cases → create that exact number of methods. No unused use cases.
    //
    // fun load<Feature>History() {
    //     _uiState.value = <Feature>UiState.Loading
    //     viewModelScope.launch {
    //         get<Feature>HistoryUseCase.executeInBackground(Unit)
    //             .onSuccess { data ->
    //                 if (data.isEmpty()) {
    //                     _uiState.value = <Feature>UiState.Empty
    //                 } else {
    //                     val content = data.map { <provided>UiMapper.map(it) }
    //                     _uiState.value = <Feature>UiState.HistorySuccess(data = content)
    //                 }
    //             }
    //             .onError { error ->
    //                 _uiState.value = <Feature>UiState.Error(errorCode = error.errorCode.toString())
    //             }
    //     }
    // }

    // ── [IF CHAN.CFG] Always last ─────────────────────────────────────────────
    // fun getIs<Feature>Enabled() = is<Feature>Enabled()
    // ↑ MUST use "get" prefix — `fun is<Feature>Enabled()` is infinite recursion.
}
```

**Constructor order:** content use case → ALL API use cases → channel config use case → mappers → any other deps.
**State:** `val uiState = _uiState` — no `.asStateFlow()`. `init {}` always loads content.
**No:** UiEffect, SharedFlow, AnalyticsManager.

---

## Screen

```kotlin
package <PACKAGE>.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.vodafone.uicomponents.loading.LoadingScreen
import <PACKAGE>.presentation.event.<Feature>UiEvent
import <PACKAGE>.presentation.state.<Feature>UiState
import <PACKAGE>.presentation.viewmodel.<Feature>ViewModel

@Composable
fun <Feature>Screen(
    viewModel: <Feature>ViewModel = hiltViewModel(),
    onBackClick: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    when (uiState) {
        is <Feature>UiState.Loading -> LoadingScreen()
        is <Feature>UiState.Success -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("TODO: Implement <Feature> UI")
            }
        }
        is <Feature>UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Error: ${(uiState as <Feature>UiState.Error).errorCode}")
            }
        }
        is <Feature>UiState.Empty -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No data available")
            }
        }
    }
}
```

---

## Constants

```kotlin
package <PACKAGE>.util

object <Feature>Constants {
    const val HOME_ROUTE = "<feature>_home"
    const val DETAIL_ROUTE = "<feature>_detail"
    const val SCREEN_HOME = "<Feature>:Home"
    const val SCREEN_DETAIL = "<Feature>:Detail"
}
```
