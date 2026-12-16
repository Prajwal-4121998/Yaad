package com.example.yaad.feature.meaning.domain

import kotlinx.coroutines.CancellationException

sealed interface CompareResult {
    data class Score(val value: Float) : CompareResult
    data class ModelMissing(val folderPath: String, val fileName: String) : CompareResult
    data object Failed : CompareResult
}

class CompareTexts(private val embedder: TextEmbedder) {
    suspend operator fun invoke(a: String, b: String): CompareResult {
        try {
            val resultA = embedder.embed(a, EmbedPurpose.SIMILARITY)
            when (resultA) {
                is EmbedResult.ModelMissing -> return CompareResult.ModelMissing(resultA.folderPath, resultA.fileName)
                is EmbedResult.Failed -> return CompareResult.Failed
                is EmbedResult.Ready -> {
                    val resultB = embedder.embed(b, EmbedPurpose.SIMILARITY)
                    when (resultB) {
                        is EmbedResult.ModelMissing -> return CompareResult.ModelMissing(resultB.folderPath, resultB.fileName)
                        is EmbedResult.Failed -> return CompareResult.Failed
                        is EmbedResult.Ready -> {
                            val score = VectorMath.dot(resultA.vector, resultB.vector)
                            return CompareResult.Score(score)
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return CompareResult.Failed
        }
    }
}
