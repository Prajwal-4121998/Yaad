package com.example.yaad.feature.search.domain

data class StoredChunk(
    val id: Long = 0,
    val noteId: Long,
    val text: String,
    val vector: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as StoredChunk
        if (id != other.id) return false
        if (noteId != other.noteId) return false
        if (text != other.text) return false
        return vector.contentEquals(other.vector)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + noteId.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + vector.contentHashCode()
        return result
    }
}

data class NewChunk(
    val text: String,
    val vector: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as NewChunk
        if (text != other.text) return false
        return vector.contentEquals(other.vector)
    }

    override fun hashCode(): Int {
        var result = text.hashCode()
        result = 31 * result + vector.contentHashCode()
        return result
    }
}
