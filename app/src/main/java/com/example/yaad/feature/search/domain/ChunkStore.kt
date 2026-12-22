package com.example.yaad.feature.search.domain

interface ChunkReader {
    suspend fun indexedNoteIds(indexKey: String): Set<Long>
    suspend fun all(indexKey: String): List<StoredChunk>
    suspend fun counts(indexKey: String): Int
}

interface ChunkWriter {
    suspend fun replace(noteId: Long, indexKey: String, chunks: List<NewChunk>)
    suspend fun deleteOtherIndexes(indexKey: String)
    suspend fun deleteNotesNotIn(ids: List<Long>)
}

interface ChunkStore : ChunkReader, ChunkWriter
