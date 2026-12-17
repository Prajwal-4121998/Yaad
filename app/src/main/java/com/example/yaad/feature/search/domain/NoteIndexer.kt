package com.example.yaad.feature.search.domain

import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.meaning.domain.EmbedPurpose
import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.meaning.domain.TextEmbedder
import com.example.yaad.feature.meaning.domain.VectorMath
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

data class IndexResult(
    val indexed: Int,
    val failed: Int,
    val modelMissing: Boolean
)

class NoteIndexer @Inject constructor(
    private val embedder: TextEmbedder,
    private val store: ChunkStore,
    private val notes: NoteRepository,
    private val settingsSource: ChunkSettingsSource,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) {
    suspend fun add(note: Note): Boolean = withContext(dispatcher) {
        val settings = settingsSource.current()
        val combined = buildString {
            append(note.title)
            append("\n")
            append(note.text)
            if (note.todos.isNotEmpty()) {
                append("\n")
                append(note.todos.joinToString("\n"))
            }
        }
        val chunkTexts = chunkText(combined, settings)
        if (chunkTexts.isEmpty()) {
            store.replace(note.id, settings.key, emptyList())
            return@withContext true
        }

        val newChunks = mutableListOf<NewChunk>()
        for (ct in chunkTexts) {
            when (val result = embedder.embed(ct, EmbedPurpose.DOCUMENT, note.title)) {
                is EmbedResult.Ready -> {
                    val normalized = VectorMath.normalize(result.vector)
                    newChunks.add(NewChunk(ct, normalized))
                }
                else -> {
                    return@withContext false
                }
            }
        }
        store.replace(note.id, settings.key, newChunks)
        true
    }

    suspend fun catchUp(): IndexResult = withContext(dispatcher) {
        val settings = settingsSource.current()
        val indexKey = settings.key
        try {
            store.deleteOtherIndexes(indexKey)
            val allNotes = notes.getNotes()
            val noteIds = allNotes.map { it.id }
            store.deleteNotesNotIn(noteIds)

            val indexedIds = store.indexedNoteIds(indexKey)
            val unindexedNotes = allNotes.filter { it.id !in indexedIds }

            var indexedCount = 0
            var failedCount = 0
            var modelMissing = false

            for (note in unindexedNotes) {
                val combined = buildString {
                    append(note.title)
                    append("\n")
                    append(note.text)
                    if (note.todos.isNotEmpty()) {
                        append("\n")
                        append(note.todos.joinToString("\n"))
                    }
                }
                val chunkTexts = chunkText(combined, settings)
                if (chunkTexts.isEmpty()) {
                    store.replace(note.id, indexKey, emptyList())
                    indexedCount++
                    continue
                }

                val newChunks = mutableListOf<NewChunk>()
                var noteSuccess = true
                for (ct in chunkTexts) {
                    when (val result = embedder.embed(ct, EmbedPurpose.DOCUMENT, note.title)) {
                        is EmbedResult.Ready -> {
                            newChunks.add(NewChunk(ct, VectorMath.normalize(result.vector)))
                        }
                        is EmbedResult.ModelMissing -> {
                            modelMissing = true
                            noteSuccess = false
                            break
                        }
                        is EmbedResult.Failed -> {
                            failedCount++
                            noteSuccess = false
                            break
                        }
                    }
                }
                if (modelMissing) {
                    break
                }
                if (noteSuccess) {
                    store.replace(note.id, indexKey, newChunks)
                    indexedCount++
                }
            }
            IndexResult(indexed = indexedCount, failed = failedCount, modelMissing = modelMissing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            IndexResult(indexed = 0, failed = 1, modelMissing = false)
        }
    }
}
