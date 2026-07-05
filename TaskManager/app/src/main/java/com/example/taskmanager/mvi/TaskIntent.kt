package com.example.taskmanager.mvi

// BUG #2: `TaskIntent` is a plain abstract class instead of a sealed class.
// A sealed class restricts subclassing to the same package/file, so the compiler
// can exhaustively check `when` branches. With an open abstract class, unknown
// intents can silently fall through a `when` without an `else`.
abstract class TaskIntent

data class AddTask(val title: String, val description: String, val priority: Int) : TaskIntent()
data class DeleteTask(val taskId: Int) : TaskIntent()
data class ToggleTask(val taskId: Int) : TaskIntent()

// BUG #3: "LoadTasks" intent is missing entirely.
// The initial load is triggered imperatively from the ViewModel's `init` block
// rather than being modelled as an explicit intent — this breaks the MVI contract
// where every state change must originate from an intent.
object UpdatePriority : TaskIntent()   // stub left in — never handled in the reducer
