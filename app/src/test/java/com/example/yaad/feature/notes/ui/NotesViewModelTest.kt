package com.example.yaad.feature.notes.ui

import app.cash.turbine.test
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.testutil.FakeNoteRepository
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun startsLoading() = runTest {
        val repo = FakeNoteRepository()
        val viewModel = NotesViewModel(repo)

        assertEquals(NotesUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun noNotes_showsEmpty() = runTest {
        val repo = FakeNoteRepository()
        val viewModel = NotesViewModel(repo)

        viewModel.uiState.test {
            val item = awaitItem()
            val state = if (item == NotesUiState.Loading) awaitItem() else item
            assertEquals(NotesUiState.Empty, state)
        }
    }

    @Test
    fun notes_showContentInRepositoryOrder() = runTest {
        val repo = FakeNoteRepository()
        val note1 = Note(1, NoteKind.BILL, "Note 1", "", null, null, emptyList(), null, Instant.now())
        val note2 = Note(2, NoteKind.INVITE, "Note 2", "", null, null, emptyList(), null, Instant.now())
        repo.notesFlow.value = listOf(note1, note2)
        val viewModel = NotesViewModel(repo)

        viewModel.uiState.test {
            val item = awaitItem()
            val content = if (item == NotesUiState.Loading) awaitItem() else item
            assertEquals(NotesUiState.Content(listOf(note1, note2)), content)
        }
    }

    @Test
    fun repositoryError_showsError() = runTest {
        val repo = FakeNoteRepository().apply {
            errorToEmit = RuntimeException("DB error")
        }
        val viewModel = NotesViewModel(repo)

        viewModel.uiState.test {
            val item = awaitItem()
            val errorState = if (item == NotesUiState.Loading) awaitItem() else item
            assertEquals(NotesUiState.Error, errorState)
        }
    }
}
