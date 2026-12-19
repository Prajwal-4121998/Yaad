package com.example.yaad.feature.ask.domain

import com.example.yaad.feature.meaning.domain.EmbedPurpose
import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.meaning.domain.TextEmbedder
import com.example.yaad.feature.notes.domain.Note
import com.example.yaad.feature.notes.domain.NoteRepository
import com.example.yaad.feature.search.domain.ChunkSettings
import com.example.yaad.feature.search.domain.ChunkSettingsSource
import com.example.yaad.feature.search.domain.ChunkStore
import com.example.yaad.feature.search.domain.NewChunk
import com.example.yaad.feature.search.domain.StoredChunk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeTextEmbedder(var result: EmbedResult = EmbedResult.Ready(floatArrayOf(1f, 0f))) : TextEmbedder {
    override suspend fun embed(text: String, purpose: EmbedPurpose, title: String): EmbedResult = result
}

class FakeChunkStore(var chunks: List<StoredChunk> = emptyList()) : ChunkStore {
    override suspend fun indexedNoteIds(indexKey: String): Set<Long> = chunks.map { it.noteId }.toSet()
    override suspend fun all(indexKey: String): List<StoredChunk> = chunks
    override suspend fun counts(): Map<String, Int> = mapOf("key" to chunks.size)
    override suspend fun replace(noteId: Long, indexKey: String, chunks: List<NewChunk>) {}
    override suspend fun deleteOtherIndexes(indexKey: String) {}
    override suspend fun deleteNotesNotIn(ids: List<Long>) {}
}

class FakeNoteRepository(var notes: List<Note> = emptyList()) : NoteRepository {
    override fun observeNotes(): Flow<List<Note>> = flowOf(notes)
    override suspend fun save(note: Note): Long = 0L
    override suspend fun getNotes(): List<Note> = notes
}

class FakeChunkSettingsSource(var settings: ChunkSettings = ChunkSettings(600, 100)) : ChunkSettingsSource {
    override fun current(): ChunkSettings = settings
    override fun update(settings: ChunkSettings) {
        this.settings = settings
    }
}
