package com.example.yaad.feature.meaning.ui

import com.example.yaad.feature.meaning.domain.CompareTexts
import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.meaning.domain.VectorMath
import com.example.yaad.testutil.FakeTextEmbedder
import com.example.yaad.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MeaningLabViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun summaryNumbers_nullCases() = runTest {
        val embedder = FakeTextEmbedder { text, _, _ ->
            EmbedResult.Ready(VectorMath.normalize(floatArrayOf(text.length.toFloat(), 1f)))
        }
        val compareTexts = CompareTexts(embedder)
        val viewModel = MeaningLabViewModel(compareTexts)

        val initialState = viewModel.uiState.value
        assertNull(initialState.lowestSame)
        assertNull(initialState.highestDifferent)

        viewModel.onEvent(MeaningLabEvent.TextAChanged("hello"))
        viewModel.onEvent(MeaningLabEvent.TextBChanged("world"))
        viewModel.onEvent(MeaningLabEvent.Compare)

        val state = viewModel.uiState.value
        assertEquals(1, state.history.size)
        assertNull(state.lowestSame)
        assertNull(state.highestDifferent)
    }

    @Test
    fun historyOrder_sortedHighestFirst() = runTest {
        val embedder = FakeTextEmbedder { text, _, _ ->
            val scoreVal = when (text) {
                "high" -> 0.9f
                "low" -> 0.2f
                else -> 0.5f
            }
            EmbedResult.Ready(VectorMath.normalize(floatArrayOf(scoreVal, 1f)))
        }
        val compareTexts = CompareTexts(embedder)
        val viewModel = MeaningLabViewModel(compareTexts)

        viewModel.onEvent(MeaningLabEvent.TextAChanged("a"))
        viewModel.onEvent(MeaningLabEvent.TextBChanged("low"))
        viewModel.onEvent(MeaningLabEvent.Compare)

        viewModel.onEvent(MeaningLabEvent.TextAChanged("a"))
        viewModel.onEvent(MeaningLabEvent.TextBChanged("high"))
        viewModel.onEvent(MeaningLabEvent.Compare)

        val state = viewModel.uiState.value
        assertEquals(2, state.history.size)
        assertTrue(state.history[0].score >= state.history[1].score)
    }

    @Test
    fun setSame_updatesSummary() = runTest {
        val embedder = FakeTextEmbedder { text, _, _ ->
            val v = when (text) {
                "t1" -> floatArrayOf(0.9f, 0.1f)
                "t3" -> floatArrayOf(0.4f, 0.6f)
                else -> floatArrayOf(0.5f, 0.5f)
            }
            EmbedResult.Ready(VectorMath.normalize(v))
        }
        val compareTexts = CompareTexts(embedder)
        val viewModel = MeaningLabViewModel(compareTexts)

        viewModel.onEvent(MeaningLabEvent.TextAChanged("a"))
        viewModel.onEvent(MeaningLabEvent.TextBChanged("t1"))
        viewModel.onEvent(MeaningLabEvent.Compare)

        viewModel.onEvent(MeaningLabEvent.TextAChanged("a"))
        viewModel.onEvent(MeaningLabEvent.TextBChanged("t3"))
        viewModel.onEvent(MeaningLabEvent.Compare)

        val state = viewModel.uiState.value
        val item1 = state.history[0]
        val item2 = state.history[1]

        viewModel.onEvent(MeaningLabEvent.SetSame(item1.id, true))
        viewModel.onEvent(MeaningLabEvent.SetSame(item2.id, false))

        val updatedState = viewModel.uiState.value
        assertNotNull(updatedState.lowestSame)
        assertNotNull(updatedState.highestDifferent)
        assertEquals(item1.id, updatedState.lowestSame!!.id)
        assertEquals(item2.id, updatedState.highestDifferent!!.id)
    }

    @Test
    fun modelMissing_state() = runTest {
        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.ModelMissing("dir", "missing.tflite")
        }
        val compareTexts = CompareTexts(embedder)
        val viewModel = MeaningLabViewModel(compareTexts)

        viewModel.onEvent(MeaningLabEvent.TextAChanged("a"))
        viewModel.onEvent(MeaningLabEvent.TextBChanged("b"))
        viewModel.onEvent(MeaningLabEvent.Compare)

        val state = viewModel.uiState.value
        assertEquals(MeaningModelState.ModelMissing("dir", "missing.tflite"), state.modelState)
    }

    @Test
    fun loadTestPairs_populatesHistory() = runTest {
        val embedder = FakeTextEmbedder { text, _, _ ->
            val score = if (text.contains("Dentist") || text.contains("Doctor")) 0.8f else 0.2f
            EmbedResult.Ready(VectorMath.normalize(floatArrayOf(score, 1f)))
        }
        val compareTexts = CompareTexts(embedder)
        val viewModel = MeaningLabViewModel(compareTexts)

        viewModel.onEvent(MeaningLabEvent.LoadTestPairs)

        val state = viewModel.uiState.value
        assertTrue(state.history.isNotEmpty())
    }
}
