package com.example.yaad.feature.snap.ui

import app.cash.turbine.test
import com.example.yaad.feature.notes.domain.NoteKind
import com.example.yaad.feature.snap.domain.NoteDraft
import com.example.yaad.feature.snap.domain.PhotoReadException
import com.example.yaad.feature.snap.domain.PhotoReadFailure
import com.example.yaad.feature.snap.domain.PhotoResult
import com.example.yaad.testutil.FakeNoteRepository
import com.example.yaad.testutil.FakePhotoReader
import com.example.yaad.testutil.MainDispatcherRule
import com.example.yaad.testutil.TestClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class SnapViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initialState_isIdle() = runTest {
        val reader = FakePhotoReader()
        val repo = FakeNoteRepository()
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
        }
    }

    @Test
    fun photoPicked_goesReadingThenReview() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Title", "Text", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            assertEquals(SnapUiState.Reading, awaitItem())
            val state = awaitItem()
            assertTrue(state is SnapUiState.Review)
        }
    }

    @Test
    fun review_isPrefilledFromDraft() = runTest {
        val draft = NoteDraft(
            kind = NoteKind.INVITE,
            title = "Party",
            text = "Bring food",
            date = LocalDate.of(2026, 4, 1),
            amount = 1840.0,
            todos = listOf("Task 1"),
            photoPath = "content://photo"
        )
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(draft, emptyList())
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            val state = awaitItem() as SnapUiState.Review
            assertEquals(NoteKind.INVITE, state.form.kind)
            assertEquals("Party", state.form.title)
            assertEquals("Bring food", state.form.text)
            assertEquals(LocalDate.of(2026, 4, 1), state.form.date)
            assertEquals("1840", state.form.amountText)
            assertEquals("Task 1", state.form.todosText)
        }
    }

    @Test
    fun review_keepsUnsureList() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "", "", null, null, emptyList(), null),
                listOf("unsure field")
            )
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            val state = awaitItem() as SnapUiState.Review
            assertEquals(listOf("unsure field"), state.unsure)
        }
    }

    @Test
    fun unreadable_showsUnreadableState() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Unreadable
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            assertEquals(SnapUiState.Reading, awaitItem())
            assertEquals(SnapUiState.Unreadable, awaitItem())
        }
    }

    @Test
    fun networkFailure_showsNetworkError() = runTest {
        val reader = FakePhotoReader().apply {
            exceptionToThrow = PhotoReadException(PhotoReadFailure.NETWORK)
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            assertEquals(SnapUiState.Reading, awaitItem())
            assertEquals(SnapUiState.Error(PhotoReadFailure.NETWORK), awaitItem())
        }
    }

    @Test
    fun unknownFailure_showsUnknownError() = runTest {
        val reader = FakePhotoReader().apply {
            exceptionToThrow = RuntimeException("Boom")
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            assertEquals(SnapUiState.Reading, awaitItem())
            assertEquals(SnapUiState.Error(PhotoReadFailure.UNKNOWN), awaitItem())
        }
    }

    @Test
    fun cancellation_isNotShownAsError() = runTest {
        val reader = FakePhotoReader().apply {
            gate = CompletableDeferred()
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            assertEquals(SnapUiState.Reading, awaitItem())
            viewModel.onEvent(SnapEvent.DiscardClicked)
            assertEquals(SnapUiState.Idle, awaitItem())
            reader.gate!!.complete(Unit)
        }
    }

    @Test
    fun retryAfterError_readsSameUriAgain() = runTest {
        val reader = FakePhotoReader().apply {
            exceptionToThrow = PhotoReadException(PhotoReadFailure.NETWORK)
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo1"))
            assertEquals(SnapUiState.Reading, awaitItem())
            assertEquals(SnapUiState.Error(PhotoReadFailure.NETWORK), awaitItem())

            reader.exceptionToThrow = null
            reader.resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Retry", "", null, null, emptyList(), null),
                emptyList()
            )
            viewModel.onEvent(SnapEvent.RetryClicked)
            assertEquals(SnapUiState.Reading, awaitItem())
            val review = awaitItem() as SnapUiState.Review
            assertEquals("Retry", review.form.title)
            assertEquals(listOf("content://photo1"), reader.calledUris.takeLast(1))
        }
    }

    @Test
    fun newPhotoWhileReading_cancelsFirstRead() = runTest {
        val reader = FakePhotoReader().apply {
            gate = CompletableDeferred()
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Photo2", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo1"))
            assertEquals(SnapUiState.Reading, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo2"))
            reader.gate!!.complete(Unit)
            val state = awaitItem()
            assertTrue(state is SnapUiState.Review)
        }
    }

    @Test
    fun discardWhileReading_cancelsAndGoesIdle() = runTest {
        val reader = FakePhotoReader().apply {
            gate = CompletableDeferred()
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo1"))
            assertEquals(SnapUiState.Reading, awaitItem())
            viewModel.onEvent(SnapEvent.DiscardClicked)
            assertEquals(SnapUiState.Idle, awaitItem())
            reader.gate!!.complete(Unit)
        }
    }

    @Test
    fun retakeFromUnreadable_goesIdle() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Unreadable
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            assertEquals(SnapUiState.Idle, awaitItem())
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            assertEquals(SnapUiState.Reading, awaitItem())
            assertEquals(SnapUiState.Unreadable, awaitItem())
            viewModel.onEvent(SnapEvent.RetakeClicked)
            assertEquals(SnapUiState.Idle, awaitItem())
        }
    }

    @Test
    fun titleChanged_updatesForm() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Old", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.TitleChanged("NewTitle"))
            val state = awaitItem() as SnapUiState.Review
            assertEquals("NewTitle", state.form.title)
        }
    }

    @Test
    fun dateChanged_updatesForm() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            val newDate = LocalDate.of(2026, 5, 20)
            viewModel.onEvent(SnapEvent.DateChanged(newDate))
            val state = awaitItem() as SnapUiState.Review
            assertEquals(newDate, state.form.date)
        }
    }

    @Test
    fun dateCleared_setsNull() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "", "", LocalDate.of(2026, 5, 20), null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.DateChanged(null))
            val state = awaitItem() as SnapUiState.Review
            assertNull(state.form.date)
        }
    }

    @Test
    fun amountBlank_savesNull() = runTest {
        val repo = FakeNoteRepository()
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, 100.0, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.AmountChanged(""))
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            assertEquals(SnapUiState.Saved, awaitItem())
            assertNull(repo.savedNotes.first().amount)
        }
    }

    @Test
    fun amount1840_savedAsDouble() = runTest {
        val repo = FakeNoteRepository()
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.AmountChanged("1840.5"))
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            assertEquals(SnapUiState.Saved, awaitItem())
            assertEquals(1840.5, repo.savedNotes.first().amount!!, 0.0001)
        }
    }

    @Test
    fun amountAbc_blocksSaveAndFlagsError() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.AmountChanged("abc"))
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            val state = awaitItem() as SnapUiState.Review
            assertTrue(state.amountInvalid)
        }
    }

    @Test
    fun amountZero_blocksSaveAndFlagsError() = runTest {
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, FakeNoteRepository(), TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.AmountChanged("0"))
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            val state = awaitItem() as SnapUiState.Review
            assertTrue(state.amountInvalid)
        }
    }

    @Test
    fun todos_savedAsTrimmedLines() = runTest {
        val repo = FakeNoteRepository()
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.TodosChanged("  Buy milk \n \n  Read book "))
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            assertEquals(SnapUiState.Saved, awaitItem())
            assertEquals(listOf("Buy milk", "Read book"), repo.savedNotes.first().todos)
        }
    }

    @Test
    fun save_callsRepositoryOnceWithEditedValues() = runTest {
        val repo = FakeNoteRepository()
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "OldTitle", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.TitleChanged("NewTitle"))
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            assertEquals(SnapUiState.Saved, awaitItem())
            assertEquals(1, repo.savedNotes.size)
            assertEquals("NewTitle", repo.savedNotes.first().title)
        }
    }

    @Test
    fun doubleSaveClick_savesOnce() = runTest {
        val repo = FakeNoteRepository()
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            viewModel.onEvent(SnapEvent.SaveClicked)
            assertEquals(SnapUiState.Saved, awaitItem())
            assertEquals(1, repo.savedNotes.size)
        }
    }

    @Test
    fun save_thenStateIsSaved() = runTest {
        val repo = FakeNoteRepository()
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            assertEquals(SnapUiState.Saved, awaitItem())
        }
    }

    @Test
    fun saveFailure_keepsReviewAndFlagsFailure() = runTest {
        val repo = FakeNoteRepository().apply {
            exceptionOnSave = RuntimeException("DB error")
        }
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.SaveClicked)
            val state = awaitItem() as SnapUiState.Review
            assertTrue(state.saveFailed)
        }
    }

    @Test
    fun discardInReview_goesIdleAndSavesNothing() = runTest {
        val repo = FakeNoteRepository()
        val reader = FakePhotoReader().apply {
            resultToReturn = PhotoResult.Read(
                NoteDraft(NoteKind.BILL, "Test", "", null, null, emptyList(), null),
                emptyList()
            )
        }
        val viewModel = SnapViewModel(reader, repo, TestClock.clock)

        viewModel.uiState.test {
            awaitItem()
            viewModel.onEvent(SnapEvent.PhotoPicked("content://photo"))
            awaitItem()
            awaitItem()
            viewModel.onEvent(SnapEvent.DiscardClicked)
            assertEquals(SnapUiState.Idle, awaitItem())
            assertTrue(repo.savedNotes.isEmpty())
        }
    }
}
