package com.example.yaad.feature.search.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction

data class ChunkIndexCount(
    val indexKey: String,
    val count: Int
)

@Dao
interface ChunkDao {
    @Query("DELETE FROM chunks WHERE noteId = :noteId AND indexKey = :indexKey")
    suspend fun deleteForNoteAndIndex(noteId: Long, indexKey: String)

    @Insert
    suspend fun insertAll(chunks: List<Chunk>)

    @Transaction
    suspend fun replaceChunks(noteId: Long, indexKey: String, chunks: List<Chunk>) {
        deleteForNoteAndIndex(noteId, indexKey)
        if (chunks.isNotEmpty()) {
            insertAll(chunks)
        }
    }

    @Query("DELETE FROM chunks WHERE indexKey != :indexKey")
    suspend fun deleteOtherIndexes(indexKey: String)

    @Query("DELETE FROM chunks WHERE noteId NOT IN (:ids)")
    suspend fun deleteNotesNotIn(ids: List<Long>)

    @Query("DELETE FROM chunks")
    suspend fun deleteAll()

    @Query("SELECT DISTINCT noteId FROM chunks WHERE indexKey = :indexKey")
    suspend fun getIndexedNoteIds(indexKey: String): List<Long>

    @Query("SELECT * FROM chunks WHERE indexKey = :indexKey")
    suspend fun getChunksForIndex(indexKey: String): List<Chunk>

    @Query("SELECT indexKey, COUNT(*) as count FROM chunks GROUP BY indexKey")
    suspend fun getCountsRaw(): List<ChunkIndexCount>

    @Query("SELECT COUNT(*) FROM chunks WHERE indexKey = :indexKey")
    suspend fun getCountForIndex(indexKey: String): Int
}
