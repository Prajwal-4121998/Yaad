package com.example.yaad.feature.meaning.domain

import com.example.yaad.feature.notes.domain.Note
import kotlinx.coroutines.CancellationException

class FindSimilarNotes(private val embedder: TextEmbedder) {
    suspend operator fun invoke(note: Note, all: List<Note>): SimilarNotesResult {
        try {
            val targetText = "${note.title}. ${note.text}".take(1000)
            val targetResult = embedder.embed(targetText, EmbedPurpose.SIMILARITY, note.title)
            when (targetResult) {
                is EmbedResult.ModelMissing -> return SimilarNotesResult.ModelMissing(targetResult.folderPath, targetResult.fileName)
                is EmbedResult.Failed -> return SimilarNotesResult.Failed
                is EmbedResult.Ready -> {
                    val targetVector = targetResult.vector
                    val candidateNotes = all.filter { it.id != note.id }
                    val similarNotes = mutableListOf<SimilarNote>()

                    for (candidate in candidateNotes) {
                        val candidateText = "${candidate.title}. ${candidate.text}".take(1000)
                        val candidateResult = embedder.embed(candidateText, EmbedPurpose.SIMILARITY, candidate.title)
                        when (candidateResult) {
                            is EmbedResult.ModelMissing -> return SimilarNotesResult.ModelMissing(candidateResult.folderPath, candidateResult.fileName)
                            is EmbedResult.Failed -> return SimilarNotesResult.Failed
                            is EmbedResult.Ready -> {
                                val score = VectorMath.dot(targetVector, candidateResult.vector)
                                if (score >= SIMILARITY_LIMIT) {
                                    similarNotes.add(SimilarNote(candidate, score))
                                }
                            }
                        }
                    }

                    val sorted = similarNotes.sortedByDescending { it.score }.take(3)
                    return SimilarNotesResult.Found(sorted)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return SimilarNotesResult.Failed
        }
    }
}
