package com.example.yaad.feature.agent.ui

import app.cash.turbine.test
import com.example.yaad.feature.agent.domain.TaskItem
import com.example.yaad.feature.agent.domain.TaskStore
import com.example.yaad.testutil.MainDispatcherRule
import com.example.yaad.testutil.TestClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class FakeTaskStore : TaskStore {
    private val _items = MutableStateFlow<List<TaskItem>>(emptyList())

    override suspend fun addIfNew(title: String, due: LocalDate?): Boolean {
        val current = _items.value
        if (current.any { it.title == title }) return false
        val newId = (current.maxOfOrNull { it.id } ?: 0L) + 1L
        _items.value = current + TaskItem(id = newId, title = title, due = due, done = false)
        return true
    }

    override fun all(): Flow<List<TaskItem>> = _items

    override suspend fun openTasks(): List<TaskItem> {
        return _items.value.filter { !it.done }
    }

    override suspend fun setDone(id: Long, done: Boolean) {
        _items.value = _items.value.map { item ->
            if (item.id == id) item.copy(done = done) else item
        }
    }

    fun setItems(items: List<TaskItem>) {
        _items.value = items
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun tasksEmptyContentOverdueToggle() = runTest {
        val taskStore = FakeTaskStore()
        val viewModel = TasksViewModel(taskStore, TestClock.clock, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            assertEquals(TasksUiState.Empty, awaitItem())

            val futureTask = TaskItem(id = 1L, title = "Future task", due = LocalDate.of(2026, 4, 1), done = false)
            val overdueTask = TaskItem(id = 2L, title = "Overdue task", due = LocalDate.of(2026, 3, 29), done = false)
            taskStore.setItems(listOf(futureTask, overdueTask))

            val contentState = awaitItem() as TasksUiState.Content
            assertEquals(2, contentState.items.size)

            val item1 = contentState.items.first { it.id == 1L }
            assertEquals("Future task", item1.title)
            assertFalse(item1.isOverdue)

            val item2 = contentState.items.first { it.id == 2L }
            assertEquals("Overdue task", item2.title)
            assertTrue(item2.isOverdue)

            viewModel.onEvent(TasksEvent.Toggle(2L, done = true))

            val updatedState = awaitItem() as TasksUiState.Content
            val updatedItem2 = updatedState.items.first { it.id == 2L }
            assertTrue(updatedItem2.done)
            assertFalse(updatedItem2.isOverdue)
        }
    }
}
