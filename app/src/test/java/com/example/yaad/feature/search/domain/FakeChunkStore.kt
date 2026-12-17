package com.example.yaad.feature.search.domain

class FakeChunkStore : ChunkStore {
    private val store = mutableMapOf<String, MutableMap<Long, List<NewChunk>>>()

    override suspend fun replace(noteId: Long, indexKey: String, chunks: List<NewChunk>) {
        store.getOrPut(indexKey) { mutableMapOf() }[noteId] = chunks
    }

    override suspend fun deleteOtherIndexes(indexKey: String) {
        val keysToRemove = store.keys.filter { it != indexKey }
        keysToRemove.forEach { store.remove(it) }
    }

    override suspend fun deleteNotesNotIn(ids: List<Long>) {
        val idSet = ids.toSet()
        for (map in store.values) {
            val keysToRemove = map.keys.filter { it !in idSet }
            keysToRemove.forEach { map.remove(it) }
        }
    }

    override suspend fun indexedNoteIds(indexKey: String): Set<Long> {
        return store[indexKey]?.keys ?: emptySet()
    }

    override suspend fun all(indexKey: String): List<StoredChunk> {
        val map = store[indexKey] ?: return emptyList()
        val result = mutableListOf<StoredChunk>()
        var idCounter = 1L
        for ((noteId, chunks) in map) {
            for (chunk in chunks) {
                result.add(StoredChunk(id = idCounter++, noteId = noteId, text = chunk.text, vector = chunk.vector))
            }
        }
        return result
    }

    override suspend fun counts(): Map<String, Int> {
        return store.mapValues { (_, map) -> map.values.sumOf { it.size } }
    }
}
