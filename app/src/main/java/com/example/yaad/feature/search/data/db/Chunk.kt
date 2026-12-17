package com.example.yaad.feature.search.data.db

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "chunks",
    indices = [Index(value = ["noteId"])]
)
data class Chunk(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val noteId: Long,
    val indexKey: String,
    val text: String,
    val vector: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Chunk
        if (id != other.id) return false
        if (noteId != other.noteId) return false
        if (indexKey != other.indexKey) return false
        if (text != other.text) return false
        return vector.contentEquals(other.vector)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + noteId.hashCode()
        result = 31 * result + indexKey.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + vector.contentHashCode()
        return result
    }
}
