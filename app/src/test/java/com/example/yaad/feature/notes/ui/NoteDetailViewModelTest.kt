package com.example.yaad.feature.notes.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.meaning.domain.FindSimilarNotes
import com.example.yaad.feature.meaning.domain.VectorMath
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.testutil.FakeNoteRepository
import com.example.yaad.testutil.FakeTextEmbedder
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class NoteDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun noteDetail_similarMapping_ready() = runTest {
        val note1 = Note(1L, NoteKind.OTHER, "Target", "Text", null, null, emptyList(), null, Instant.now())
        val note2 = Note(2L, NoteKind.OTHER, "Similar Note", "Text", null, null, emptyList(), null, Instant.now())
        val repo = FakeNoteRepository().apply {
            notesFlow.value = listOf(note1, note2)
        }

        val embedder = FakeTextEmbedder { text, _, _ ->
            val v = if (text.contains("Target")) floatArrayOf(1f, 0f) else floatArrayOf(0.9f, 0.1f)
            EmbedResult.Ready(VectorMath.normalize(v))
        }
        val findSimilarNotes = FindSimilarNotes(embedder)
        val savedStateHandle = SavedStateHandle(mapOf("noteId" to 1L))

        val viewModel = NoteDetailViewModel(savedStateHandle, repo, findSimilarNotes)

        viewModel.uiState.test {
            val item = awaitItem()
            val contentState = if (item is NoteDetailUiState.Loading) awaitItem() else item
            assertTrue(contentState is NoteDetailUiState.Content)
            val content = contentState as NoteDetailUiState.Content
            assertEquals(note1, content.note)

            val similar = content.similar
            val readySimilar = if (similar is SimilarUiState.Loading) {
                var sim: SimilarUiState = similar
                while (sim is SimilarUiState.Loading) {
                    val nextState = awaitItem()
                    if (nextState is NoteDetailUiState.Content) {
                        sim = nextState.similar
                    }
                }
                sim
            } else {
                similar
            }

            assertTrue(readySimilar is SimilarUiState.Ready)
            val ready = readySimilar as SimilarUiState.Ready
            assertEquals(1, ready.items.size)
            assertEquals("Similar Note", ready.items[0].title)
        }
    }

    @Test
    fun noteDetail_notFound() = runTest {
        val repo = FakeNoteRepository().apply {
            notesFlow.value = emptyList()
        }
        val embedder = FakeTextEmbedder()
        val findSimilarNotes = FindSimilarNotes(embedder)
        val savedStateHandle = SavedStateHandle(mapOf("noteId" to 999L))

        val viewModel = NoteDetailViewModel(savedStateHandle, repo, findSimilarNotes)

        viewModel.uiState.test {
            val item = awaitItem()
            val state = if (item is NoteDetailUiState.Loading) awaitItem() else item
            assertEquals(NoteDetailUiState.NotFound, state)
        }
    }

    @Test
    fun noteDetail_modelMissing() = runTest {
        val note1 = Note(1L, NoteKind.OTHER, "Target", "Text", null, null, emptyList(), null, Instant.now())
        val repo = FakeNoteRepository().apply {
            notesFlow.value = listOf(note1)
        }

        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.ModelMissing("folder", "model.tflite")
        }
        val findSimilarNotes = FindSimilarNotes(embedder)
        val savedStateHandle = SavedStateHandle(mapOf("noteId" to 1L))

        val viewModel = NoteDetailViewModel(savedStateHandle, repo, findSimilarNotes)

        viewModel.uiState.test {
            var state = awaitItem()
            while (state is NoteDetailUiState.Loading || (state is NoteDetailUiState.Content && state.similar is SimilarUiState.Loading)) {
                state = awaitItem()
            }
            assertTrue(state is NoteDetailUiState.Content)
            val content = state as NoteDetailUiState.Content
            assertEquals(SimilarUiState.ModelMissing("folder", "model.tflite"), content.similar)
        }
    }
}
