package com.example.yaad.feature.search.data

import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.meaning.data.ModelFileProvider
import com.example.yaad.feature.search.data.VectorCodec.toBytes
import com.example.yaad.feature.search.data.VectorCodec.toFloats
import com.example.yaad.feature.search.data.db.Chunk
import com.example.yaad.feature.search.data.db.ChunkDao
import com.example.yaad.feature.search.domain.ChunkReader
import com.example.yaad.feature.search.domain.ChunkStore
import com.example.yaad.feature.search.domain.ChunkWriter
import com.example.yaad.feature.search.domain.NewChunk
import com.example.yaad.feature.search.domain.StoredChunk
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

fun indexKeyFor(modelFileName: String, settingsKey: String): String =
    "$modelFileName|$settingsKey"

@Singleton
class RoomChunkStore @Inject constructor(
    private val chunkDao: ChunkDao,
    private val modelFileProvider: ModelFileProvider,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) : ChunkStore, ChunkReader, ChunkWriter {

    private fun prefixedKey(rawKey: String): String =
        indexKeyFor(modelFileProvider.fileName, rawKey)

    override suspend fun replace(noteId: Long, indexKey: String, chunks: List<NewChunk>): Unit =
        withContext(dispatcher) {
            val key = prefixedKey(indexKey)
            val entities = chunks.map { chunk ->
                Chunk(
                    noteId = noteId,
                    indexKey = key,
                    text = chunk.text,
                    vector = chunk.vector.toBytes()
                )
            }
            chunkDao.replaceChunks(noteId, key, entities)
        }

    override suspend fun deleteOtherIndexes(indexKey: String): Unit = withContext(dispatcher) {
        val key = prefixedKey(indexKey)
        chunkDao.deleteOtherIndexes(key)
    }

    override suspend fun deleteNotesNotIn(ids: List<Long>): Unit = withContext(dispatcher) {
        if (ids.isEmpty()) {
            chunkDao.deleteAll()
        } else {
            chunkDao.deleteNotesNotIn(ids)
        }
    }

    override suspend fun indexedNoteIds(indexKey: String): Set<Long> = withContext(dispatcher) {
        val key = prefixedKey(indexKey)
        chunkDao.getIndexedNoteIds(key).toSet()
    }

    override suspend fun all(indexKey: String): List<StoredChunk> = withContext(dispatcher) {
        val key = prefixedKey(indexKey)
        chunkDao.getChunksForIndex(key).map { entity ->
            StoredChunk(
                id = entity.id,
                noteId = entity.noteId,
                text = entity.text,
                vector = entity.vector.toFloats()
            )
        }
    }

    override suspend fun counts(indexKey: String): Int = withContext(dispatcher) {
        val key = prefixedKey(indexKey)
        chunkDao.getCountForIndex(key)
    }
}
