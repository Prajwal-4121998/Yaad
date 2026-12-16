package com.example.yaad.feature.meaning.domain

import com.example.yaad.testutil.FakeTextEmbedder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompareTextsTest {

    @Test
    fun compareTexts_defaultTestPairs_respectsSimilarityLimit() = runTest {
        for (pair in DefaultTestPairs.pairs) {
            val embedder = FakeTextEmbedder { text, _, _ ->
                val vector = if (text == pair.a) {
                    floatArrayOf(1f, 0f)
                } else if (text == pair.b) {
                    if (pair.same) floatArrayOf(0.9f, 0.1f) else floatArrayOf(0f, 1f)
                } else {
                    floatArrayOf(1f, 0f)
                }
                EmbedResult.Ready(VectorMath.normalize(vector))
            }
            val compareTexts = CompareTexts(embedder)
            val result = compareTexts(pair.a, pair.b)
            assertTrue(result is CompareResult.Score)
            val score = (result as CompareResult.Score).value
            if (pair.same) {
                assertTrue("Expected score >= SIMILARITY_LIMIT for same pair: ${pair.a} & ${pair.b}, got $score", score >= SIMILARITY_LIMIT)
            } else {
                assertTrue("Expected score < SIMILARITY_LIMIT for different pair: ${pair.a} & ${pair.b}, got $score", score < SIMILARITY_LIMIT)
            }
        }
    }

    @Test
    fun compareTexts_modelMissing_passesThrough() = runTest {
        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.ModelMissing("folder", "model.tflite")
        }
        val compareTexts = CompareTexts(embedder)
        val result = compareTexts("a", "b")
        assertEquals(CompareResult.ModelMissing("folder", "model.tflite"), result)
    }

    @Test
    fun compareTexts_failed_passesThrough() = runTest {
        val embedder = FakeTextEmbedder { _, _, _ ->
            EmbedResult.Failed
        }
        val compareTexts = CompareTexts(embedder)
        val result = compareTexts("a", "b")
        assertEquals(CompareResult.Failed, result)
    }
}
