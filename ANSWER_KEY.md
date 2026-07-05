# Code Review Answer Key — TaskManager App
## 55 bugs across 7 files

---

### data/Task.kt

| # | Bug | Fix |
|---|-----|-----|
| 1 | `var` fields on data class — MVI model is mutable | Change every field to `val` |

---

### mvi/TaskIntent.kt

| # | Bug | Fix |
|---|-----|-----|
| 2 | `abstract class` instead of `sealed class` — compiler can't check exhaustiveness | `sealed class TaskIntent` |
| 3 | No `LoadTasks` intent — initial load is an invisible side-effect | Add `object LoadTasks : TaskIntent()`, dispatch from UI |

---

### mvi/TaskState.kt

| # | Bug | Fix |
|---|-----|-----|
| 4 | `var` fields + `MutableList` — state is not a true snapshot; `copy()` shares the list reference | `val tasks: List<Task>`, all fields `val` |

---

### data/TaskRepository.kt

| # | Bug | Fix |
|---|-----|-----|
| 5 | Non-`@Volatile` singleton — two threads can both see `null` and create duplicate instances | `@Volatile` + double-checked locking, or `object`, or DI |
| 6 | `mutableListOf` shared across coroutines without synchronisation — `ConcurrentModificationException` | `CopyOnWriteArrayList` or single-threaded dispatcher confinement |
| 7 | `toggleTaskCompletion` calls `find` twice — NPE race between the two calls | Store `find` in `val`, null-check once |

---

### data/remote/TaskRemoteDataSource.kt

| # | Bug | Fix |
|---|-----|-----|
| 27 | `Channel(UNLIMITED)` never closed — unbounded memory growth when consumer is slow | Use bounded `Channel(BUFFERED)` or `SharedFlow`; close in `onCleared` |
| 28 | `flow { }` builder with emission from a child coroutine — `IllegalStateException` at runtime | Use `channelFlow { }` |
| 29 | Flow has no `flowOn` — simulated IO runs on the caller's (Main) dispatcher | Add `.flowOn(Dispatchers.IO)` |
| 30 | `runBlocking` inside a `suspend` fun — blocks thread pool, defeats cancellation | Remove `runBlocking`; the function is already suspending |

---

### domain/GetTaskStatsUseCase.kt

| # | Bug | Fix |
|---|-----|-----|
| 31 | `pendingRate` is redundant (`1 - completionRate`) — consistency hazard if one is updated | Remove field; derive at call site |
| 32 | O(n²) algorithm — `getRelatedTasks` scans the full list for every task | `groupBy { it.priority }` once, then O(1) lookup per task |

---

### domain/SearchTasksUseCase.kt

| # | Bug | Fix |
|---|-----|-----|
| 33 | `flatMapLatest` on a purely synchronous in-memory filter — no cancellation benefit, silently drops fast emissions | Replace with `.map { q -> allTasks.filter {…} }` |
| 34 | `delay(300)` inside the flow body is not debounce — adds lag per keystroke, not a quiet-period guard | Apply `.debounce(300)` on `query` flow before `flatMapLatest`, remove `delay` inside |
| 35 | Case-sensitive, untrimmed search — "Buy" ≠ "buy", "task " ≠ "task" | `q.trim().lowercase()` vs `task.title.lowercase()` |
| 36 | Use case holds a snapshot of `allTasks` at construction — goes stale after any mutation | Accept `Flow<List<Task>>` and `combine` with query flow |

---

### viewmodel/SearchViewModel.kt

| # | Bug | Fix |
|---|-----|-----|
| 37 | `SharingStarted.Eagerly` — upstream never pauses, leaks resources in background | `SharingStarted.WhileSubscribed(5_000)` |
| 38 | `allTasks.value` read at construction time (before the load coroutine runs) — always empty list | Pass a `Flow<List<Task>>` into the use case; read value inside a flow operator |
| 39 | `catch { emit(emptyList()) }` swallows all exceptions silently — user sees blank screen | Catch and emit an error state |
| 40 | `isEmpty` flag in `SearchUiState` is redundant and can drift from `results.isEmpty()` | Remove field; check at the call site |
| 41 | `viewModelScope.launch` just to set a `MutableStateFlow.value` — unnecessary scheduling lag | Set `searchUseCase.query.value = query` directly; no coroutine needed |

---

### viewmodel/TaskViewModel.kt

| # | Bug | Fix |
|---|-----|-----|
| 8 | `MutableStateFlow` exposed publicly — UI can bypass the reducer | Private `_taskState`, expose `val taskState = _taskState.asStateFlow()` |
| 9 | Repository/data sources instantiated directly — untestable | Inject via constructor / Hilt |
| 10 | `init` triggers load imperatively — not via a `LoadTasks` intent | Dispatch `LoadTasks`; handle in `processIntent` |
| 11 | `GlobalScope.launch` instead of `viewModelScope.launch` — coroutine outlives ViewModel | `viewModelScope.launch` |
| 12 | No exception handling in `loadTasks` — crash on any error | `try/catch` or `CoroutineExceptionHandler`; emit `errorMessage` to state |
| 13 | IO work on `Dispatchers.Main` — ANR | `Dispatchers.IO` or `withContext(Dispatchers.IO)` inside repository |
| 14 | `System.currentTimeMillis().toInt()` — Int overflow → ID collisions | `Long` IDs or `UUID.randomUUID()` |
| 15 | Full reload after every mutation — O(n) latency + spinner on every write | Optimistic local state update; reload only on error |
| 16 | `UpdatePriority` intent silently dropped — no sealed class to warn | Add branch; fix intent hierarchy to sealed |
| 17 | Filter function exposed as ViewModel API — breaks single source of truth | Model filtered list in `TaskState`, emit it through the `StateFlow` |
| 42 | `val stats = MutableStateFlow(null)` — independent copy of `_stats`, never updated | `val stats: StateFlow<TaskStats?> = _stats.asStateFlow()` |
| 43 | Remote update flow lacks `distinctUntilChanged` — same data causes recomposition every 5 s | Add `.distinctUntilChanged()` before `collect` |
| 44 | `distinctBy` keeps first occurrence — local stale copy wins over server update | Merge maps preferring remote version (compare by timestamp or always prefer remote) |
| 45 | `async { repository.addTask() }` never awaited — exception swallowed, `loadTasks` races the insert | `.await()` the Deferred, or use `launch` with `loadTasks()` inside |
| 46 | `withContext(NonCancellable)` wraps the entire delete — coroutine leaks when ViewModel is cleared | Use `NonCancellable` only in `finally` for tiny critical cleanup |
| 47 | Concurrent `ToggleTask` intents race each other — double-toggle + two racing reloads | Process intents sequentially via a `Channel<TaskIntent>` + single consumer |
| 48 | `onCleared` not overridden — `taskUpdateChannel` never closed, suspended senders/receivers leak | Override `onCleared()` and call `remoteDataSource.taskUpdateChannel.close()` |

---

### ui/TaskScreen.kt

| # | Bug | Fix |
|---|-----|-----|
| 18 | `TaskViewModel()` created in composable default arg — new instance on every recomposition | `viewModel<TaskViewModel>()` from lifecycle-viewmodel-compose |
| 19 | `mutableStateOf` without `remember` — text fields reset on every recomposition | `var x by remember { mutableStateOf("") }` |
| 20 | Hardcoded English strings throughout — not localisable | Move to `strings.xml`; use `stringResource(R.string.*)` |
| 21 | `items(list)` without `key` — wrong animations, stale child state on reorder/delete | `items(list, key = { it.id }) { … }` |
| 22 | `errorMessage` in state never rendered in the UI | `state.errorMessage?.let { Text(it, color = Color.Red) }` |
| 23 | No input validation before dispatching `AddTask` — blank tasks stored | Check `titleInput.isNotBlank()` |
| 24 | `priorityInput.toInt()` — `NumberFormatException` on non-numeric input | `priorityInput.toIntOrNull() ?: 0` |
| 25 | `getPriorityColor` called unconditionally on every recompose | `remember(task.priority) { getPriorityColor(task.priority) }` |
| 26 | Magic numbers 1/2/3 for priority with no documentation | `Priority` enum with a `color` extension property |

---

### ui/StatsScreen.kt

| # | Bug | Fix |
|---|-----|-----|
| 49 | `LaunchedEffect(Unit)` — fires once; search never updates when `searchQuery` changes | `LaunchedEffect(searchQuery) { searchViewModel.onQueryChanged(searchQuery) }` |
| 50 | `derivedStateOf` without `remember` — creates a new derived state object every recomposition, negating the optimisation | `val sorted by remember { derivedStateOf { … } }` |
| 51 | Raw `Float * 100` printed — shows "66.666668%" | `"%.0f%%".format(rate * 100)` or `roundToInt()` |
| 52 | Search results and full task list are from two different, unsynced sources | Use a single `StateFlow<List<Task>>` from the ViewModel; filter client-side |
| 53 | `itemsIndexed` used when index is unused — `items` is sufficient | Replace with `items(list) { task -> … }` |
| 54 | `items(sortedTasks.size) { index -> sortedTasks[index] }` — `IndexOutOfBoundsException` if list shrinks between count and render | `items(sortedTasks, key = { it.id }) { task -> TaskRow(task) }` |
| 55 | `statusColor` and `priorityLabel` computed unconditionally per item per recompose inside LazyColumn | `remember(task.isCompleted) { … }` / `remember(task.priority) { … }` |

---

## Grading Rubric

| Category | Bugs | Points |
|---|---|---|
| Coroutine / lifecycle (GlobalScope, NonCancellable, runBlocking, async without await, race conditions) | 11, 27–30, 45–48 | 25 |
| MVI architecture (sealed class, state immutability, intent coverage, single source of truth) | 2–4, 8, 10, 16–17, 42 | 20 |
| Flow correctness (flowOn, distinctUntilChanged, stateIn, flatMapLatest misuse, catch misuse) | 33–37, 39, 43–44 | 20 |
| Data safety & concurrency (singleton, shared mutable list, double-find race, Int overflow, channel leak) | 5–7, 14, 27–28 | 15 |
| Compose correctness (remember, derivedStateOf, LaunchedEffect key, LazyColumn key, ViewModel in composable) | 18–19, 21, 49–50, 54 | 12 |
| Code quality & UX (validation, hardcoded strings, O(n²), magic numbers, redundant fields) | 1, 20, 22–26, 31–32, 40, 51–53, 55 | 8 |
| **Total** | **55** | **100** |

**Chapter Lead bar:** 40+ bugs identified with correct root-cause explanation and API-level fix.  
**Senior bar:** 25–39 bugs, correct fixes, some gaps on subtle Flow/coroutine issues.  
**Mid-level bar:** 15–24 bugs — catches obvious Compose and architecture issues but misses concurrency and Flow subtleties.
