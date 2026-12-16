package com.example.yaad.testutil

import com.example.yaad.feature.meaning.domain.EmbedPurpose
import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.meaning.domain.TextEmbedder
import com.example.yaad.feature.meaning.domain.VectorMath

class FakeTextEmbedder(
    private val embedHandler: suspend (text: String, purpose: EmbedPurpose, title: String) -> EmbedResult = { text, _, _ ->
        val v = floatArrayOf(text.hashCode().toFloat(), 1f, 0f)
        EmbedResult.Ready(VectorMath.normalize(v))
    }
) : TextEmbedder {
    override suspend fun embed(text: String, purpose: EmbedPurpose, title: String): EmbedResult {
        return embedHandler(text, purpose, title)
    }
}
