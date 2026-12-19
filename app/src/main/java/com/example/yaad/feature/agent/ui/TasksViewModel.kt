package com.example.yaad.feature.agent.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.agent.domain.TaskStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskStore: TaskStore,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val uiState: StateFlow<TasksUiState> = taskStore.all()
        .map { items ->
            if (items.isEmpty()) {
                TasksUiState.Empty
            } else {
                val today = LocalDate.now(clock)
                val uiItems = items.map { item ->
                    TaskUiItem(
                        id = item.id,
                        title = item.title,
                        due = item.due,
                        done = item.done,
                        isOverdue = item.due != null && item.due.isBefore(today) && !item.done
                    )
                }
                TasksUiState.Content(uiItems)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TasksUiState.Loading
        )

    fun onEvent(event: TasksEvent) {
        when (event) {
            is TasksEvent.Toggle -> {
                viewModelScope.launch(ioDispatcher) {
                    taskStore.setDone(event.id, event.done)
                }
            }
        }
    }
}
