package com.example.yaad.feature.meaning.domain

sealed interface EmbedResult {
    class Ready(val vector: FloatArray) : EmbedResult {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (javaClass != other?.javaClass) return false
            other as Ready
            return vector.contentEquals(other.vector)
        }

        override fun hashCode(): Int {
            return vector.contentHashCode()
        }
    }

    data class ModelMissing(val folderPath: String, val fileName: String) : EmbedResult

    data object Failed : EmbedResult
}
