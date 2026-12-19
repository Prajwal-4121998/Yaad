package com.example.yaad.feature.agent.ui

import java.time.LocalDate

data class TaskUiItem(
    val id: Long,
    val title: String,
    val due: LocalDate?,
    val done: Boolean,
    val isOverdue: Boolean
)

sealed interface TasksUiState {
    data object Loading : TasksUiState
    data object Empty : TasksUiState
    data class Content(val items: List<TaskUiItem>) : TasksUiState
}

sealed interface TasksEvent {
    data class Toggle(val id: Long, val done: Boolean) : TasksEvent
}
