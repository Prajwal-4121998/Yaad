package com.example.yaad.feature.ask.ui

import app.cash.turbine.test
import com.example.yaad.feature.ask.domain.AskCitation
import com.example.yaad.feature.ask.domain.AskException
import com.example.yaad.feature.ask.domain.AskResult
import com.example.yaad.feature.ask.domain.AskSource
import com.example.yaad.feature.ask.domain.AskStage
import com.example.yaad.feature.ask.domain.NotesAnswer
import com.example.yaad.feature.ask.domain.NotesAsker
import com.example.yaad.feature.ask.domain.Reason
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class FakeNotesAsker : NotesAsker {
    var askHandler: (suspend (String, (AskStage) -> Unit) -> AskResult)? = null

    override suspend fun ask(question: String, onStage: (AskStage) -> Unit): AskResult {
        val handler = askHandler ?: throw IllegalStateException("askHandler not set")
        return handler(question, onStage)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AskViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createSampleNote(id: Long = 1L) = Note(
        id = id,
        kind = NoteKind.OTHER,
        title = "Sample Note",
        text = "Sample Text",
        date = null,
        amount = null,
        todos = emptyList(),
        photoPath = null,
        createdAt = Instant.now()
    )

    @Test
    fun stagesInOrder_thenGrounded() = runTest {
        val asker = FakeNotesAsker()
        val note = createSampleNote(1L)
        val source = AskSource(1, note, "Sample Text")
        val citation = AskCitation(source, "Sample quote")

        asker.askHandler = { _, onStage ->
            onStage(AskStage.Searching)
            delay(10)
            onStage(AskStage.Reading(2))
            delay(10)
            AskResult(
                answer = NotesAnswer.Grounded("Answer text", listOf(citation)),
                sentCount = 2
            )
        }

        val viewModel = AskViewModel(asker, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            assertEquals(AskUiState(), awaitItem())

            viewModel.onEvent(AskEvent.DraftChanged("Where are my keys?"))
            assertEquals(AskUiState(draft = "Where are my keys?"), awaitItem())

            viewModel.onEvent(AskEvent.Send)

            // Stage 1: Searching
            val searchingState = awaitItem()
            assertEquals("", searchingState.draft)
            assertEquals(1, searchingState.turns.size)
            assertEquals(
                AskTurn.Status.Working(AskStage.Searching),
                searchingState.turns.first().status
            )

            // Stage 2: Reading
            val readingState = awaitItem()
            assertEquals(
                AskTurn.Status.Working(AskStage.Reading(2)),
                readingState.turns.first().status
            )

            // Final: Grounded
            val groundedState = awaitItem()
            assertEquals(
                AskTurn.Status.Grounded("Answer text", listOf(citation), 2),
                groundedState.turns.first().status
            )
        }
    }

    @Test
    fun notInNotes_sentCountZero() = runTest {
        val asker = FakeNotesAsker()
        asker.askHandler = { _, _ ->
            AskResult(
                answer = NotesAnswer.NotInNotes(Reason.NoCloseNote),
                sentCount = 0
            )
        }

        val viewModel = AskViewModel(asker, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(AskEvent.DraftChanged("Unrelated question"))
        viewModel.onEvent(AskEvent.Send)

        val finalState = viewModel.uiState.value
        val turn = finalState.turns.first()
        assertEquals(
            AskTurn.Status.NotInNotes(Reason.NoCloseNote, 0),
            turn.status
        )
    }

    @Test
    fun networkFailure_failedAndDraftRestored() = runTest {
        val asker = FakeNotesAsker()
        asker.askHandler = { _, _ ->
            throw AskException(retryable = true, message = "Network error")
        }

        val viewModel = AskViewModel(asker, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(AskEvent.DraftChanged("What is my passcode?"))
        viewModel.onEvent(AskEvent.Send)

        val failedState = viewModel.uiState.value
        assertEquals("What is my passcode?", failedState.draft)
        val turn = failedState.turns.first()
        assertEquals(
            AskTurn.Status.Failed(retryable = true),
            turn.status
        )
    }

    @Test
    fun retrySucceeds() = runTest {
        val asker = FakeNotesAsker()
        var callCount = 0
        asker.askHandler = { _, _ ->
            callCount++
            if (callCount == 1) {
                throw AskException(retryable = true, message = "Error")
            } else {
                AskResult(
                    answer = NotesAnswer.Grounded("Success", emptyList()),
                    sentCount = 1
                )
            }
        }

        val viewModel = AskViewModel(asker, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(AskEvent.DraftChanged("Question for retry"))
        viewModel.onEvent(AskEvent.Send)

        val failedState = viewModel.uiState.value
        val turnId = failedState.turns.first().id
        assertEquals(
            AskTurn.Status.Failed(retryable = true),
            failedState.turns.first().status
        )
        assertEquals("Question for retry", failedState.draft)

        viewModel.onEvent(AskEvent.DraftChanged(""))
        viewModel.onEvent(AskEvent.Retry(turnId))

        val succeededState = viewModel.uiState.value
        assertEquals(1, succeededState.turns.size)
        assertEquals(turnId, succeededState.turns.first().id)
        assertEquals(
            AskTurn.Status.Grounded("Success", emptyList(), 1),
            succeededState.turns.first().status
        )
    }

    @Test
    fun blankSendIgnored() = runTest {
        val asker = FakeNotesAsker()
        val viewModel = AskViewModel(asker, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(AskEvent.DraftChanged("   "))
        viewModel.onEvent(AskEvent.Send)

        val state = viewModel.uiState.value
        assertEquals("   ", state.draft)
        assertTrue(state.turns.isEmpty())
    }

    @Test
    fun sendWhileWorkingIgnored() = runTest {
        val asker = FakeNotesAsker()
        asker.askHandler = { _, onStage ->
            onStage(AskStage.Searching)
            delay(100)
            AskResult(NotesAnswer.NotInNotes(Reason.NoCloseNote), 0)
        }

        val viewModel = AskViewModel(asker, mainDispatcherRule.testDispatcher)

        viewModel.uiState.test {
            assertEquals(AskUiState(), awaitItem())

            viewModel.onEvent(AskEvent.DraftChanged("Question 1"))
            assertEquals(AskUiState(draft = "Question 1"), awaitItem())

            viewModel.onEvent(AskEvent.Send)
            val workingState = awaitItem()
            assertEquals(1, workingState.turns.size)
            assertTrue(workingState.turns.first().status is AskTurn.Status.Working)

            viewModel.onEvent(AskEvent.DraftChanged("Question 2"))
            assertEquals("Question 2", awaitItem().draft)

            viewModel.onEvent(AskEvent.Send)
            // Working send ignored

            val finishedState = awaitItem()
            assertEquals(1, finishedState.turns.size)
            assertEquals("Question 1", finishedState.turns.first().question)
            assertEquals("Question 2", finishedState.draft)
        }
    }

    @Test
    fun openSourceEffect() = runTest {
        val asker = FakeNotesAsker()
        val note = createSampleNote(42L)
        val source = AskSource(1, note, "Full text")
        val citation = AskCitation(source, "exact quote")
        asker.askHandler = { _, _ ->
            AskResult(
                answer = NotesAnswer.Grounded("Answer text", listOf(citation)),
                sentCount = 1
            )
        }

        val viewModel = AskViewModel(asker, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(AskEvent.DraftChanged("Question"))
        viewModel.onEvent(AskEvent.Send)
        val turnId = viewModel.uiState.value.turns.first().id

        viewModel.effects.test {
            viewModel.onEvent(AskEvent.OpenSource(turnId, citationIndex = 0))
            assertEquals(AskEffect.OpenNote(42L, "exact quote"), awaitItem())
        }
    }

    @Test
    fun searchInsteadEffectCarriesQuestion() = runTest {
        val asker = FakeNotesAsker()
        asker.askHandler = { _, _ ->
            AskResult(
                answer = NotesAnswer.NotInNotes(Reason.NoCloseNote),
                sentCount = 0
            )
        }

        val viewModel = AskViewModel(asker, mainDispatcherRule.testDispatcher)

        viewModel.onEvent(AskEvent.DraftChanged("Find my passport"))
        viewModel.onEvent(AskEvent.Send)
        val turnId = viewModel.uiState.value.turns.first().id

        viewModel.effects.test {
            viewModel.onEvent(AskEvent.SearchInstead(turnId))
            assertEquals(AskEffect.OpenSearch("Find my passport"), awaitItem())
        }
    }
}
