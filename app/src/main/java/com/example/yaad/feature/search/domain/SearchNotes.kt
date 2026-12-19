package com.example.yaad.feature.search.domain

import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.meaning.domain.EmbedPurpose
import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.meaning.domain.TextEmbedder
import com.example.yaad.feature.meaning.domain.VectorMath
import com.example.yaad.feature.notes.domain.NoteRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

data class NoteHit(
    val noteId: Long,
    val bestChunkText: String,
    val cosine: Float,
    val wordCount: Int
)

data class SearchResult(
    val hits: List<NoteHit>,
    val meaningAvailable: Boolean
)

class SearchNotes @Inject constructor(
    private val embedder: TextEmbedder,
    private val store: ChunkStore,
    private val notes: NoteRepository,
    private val settingsSource: ChunkSettingsSource,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) {
    private val stopList = setOf(
        "the", "and", "a", "an", "in", "to", "of", "is", "it", "that", "this",
        "for", "on", "with", "as", "at", "by", "be", "or", "from", "are", "was",
        "were", "has", "have", "had"
    )

    private fun tokenize(text: String): List<String> {
        return text.lowercase()
            .split(Regex("[^\\p{L}\\p{M}\\p{N}]+"))
            .filter { it.length > 2 && it !in stopList }
    }

    suspend fun byWords(query: String): List<NoteHit> = withContext(dispatcher) {
        val queryWords = tokenize(query)
        if (queryWords.isEmpty()) return@withContext emptyList()

        val settings = settingsSource.current()
        val allNotes = notes.getNotes()
        val validNoteIds = allNotes.map { it.id }.toSet()
        val storedChunks = store.all(settings.key)

        val chunksByNote = storedChunks.filter { it.noteId in validNoteIds }.groupBy { it.noteId }

        val hits = mutableListOf<NoteHit>()
        for ((noteId, chunks) in chunksByNote) {
            var bestChunkText = ""
            var maxMatchCount = 0

            for (chunk in chunks) {
                val chunkWords = tokenize(chunk.text).toSet()
                val matches = queryWords.count { qw -> qw in chunkWords }
                if (matches > maxMatchCount) {
                    maxMatchCount = matches
                    bestChunkText = chunk.text
                }
            }

            if (maxMatchCount > 0) {
                if (bestChunkText.isEmpty() && chunks.isNotEmpty()) {
                    bestChunkText = chunks.first().text
                }
                hits.add(
                    NoteHit(
                        noteId = noteId,
                        bestChunkText = bestChunkText,
                        cosine = 0f,
                        wordCount = maxMatchCount
                    )
                )
            }
        }

        hits.sortedByDescending { it.wordCount }
    }

    suspend fun byMeaning(query: String): SearchResult = withContext(dispatcher) {
        val settings = settingsSource.current()
        val allNotes = notes.getNotes()
        val validNoteIds = allNotes.map { it.id }.toSet()

        val embedResult = embedder.embed(query, EmbedPurpose.QUERY)
        if (embedResult !is EmbedResult.Ready) {
            return@withContext SearchResult(emptyList(), meaningAvailable = false)
        }

        val queryVector = VectorMath.normalize(embedResult.vector)
        val storedChunks = store.all(settings.key)
        val chunksByNote = storedChunks.filter { it.noteId in validNoteIds }.groupBy { it.noteId }

        val hits = mutableListOf<NoteHit>()
        for ((noteId, chunks) in chunksByNote) {
            var bestCosine = -1f
            var bestText = ""
            for (chunk in chunks) {
                val cos = VectorMath.dot(chunk.vector, queryVector)
                if (cos > bestCosine) {
                    bestCosine = cos
                    bestText = chunk.text
                }
            }
            if (bestCosine >= 0f) {
                hits.add(
                    NoteHit(
                        noteId = noteId,
                        bestChunkText = bestText,
                        cosine = bestCosine,
                        wordCount = 0
                    )
                )
            }
        }

        val sortedHits = hits.sortedByDescending { it.cosine }
        SearchResult(sortedHits, meaningAvailable = true)
    }

    suspend fun search(query: String): SearchResult = withContext(dispatcher) {
        val wordHits = byWords(query)
        val meaningResult = byMeaning(query)

        if (!meaningResult.meaningAvailable) {
            return@withContext SearchResult(wordHits, meaningAvailable = false)
        }

        val topWordHits = wordHits.take(20)
        val topMeaningHits = meaningResult.hits.take(20)

        val rrfScores = mutableMapOf<Long, Float>()
        val hitMap = mutableMapOf<Long, NoteHit>()

        topWordHits.forEachIndexed { index, hit ->
            val rank = index + 1
            rrfScores[hit.noteId] = rrfScores.getOrDefault(hit.noteId, 0f) + (1f / (60f + rank))
            hitMap[hit.noteId] = hit
        }

        topMeaningHits.forEachIndexed { index, hit ->
            val rank = index + 1
            rrfScores[hit.noteId] = rrfScores.getOrDefault(hit.noteId, 0f) + (1f / (60f + rank))
            val existing = hitMap[hit.noteId]
            if (existing != null) {
                hitMap[hit.noteId] = existing.copy(cosine = hit.cosine)
            } else {
                hitMap[hit.noteId] = hit
            }
        }

        val sortedNoteIds = rrfScores.entries.sortedByDescending { it.value }.map { it.key }
        val finalHits = sortedNoteIds.mapNotNull { hitMap[it] }

        SearchResult(finalHits, meaningAvailable = true)
    }
}
