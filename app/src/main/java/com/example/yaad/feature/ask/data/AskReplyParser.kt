package com.example.yaad.feature.ask.data

import com.example.yaad.feature.ask.domain.ModelReply
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import java.io.IOException

private val jsonParser = Json { ignoreUnknownKeys = true }

fun parseAskReply(json: String): ModelReply {
    if (json.isBlank()) {
        return ModelReply(found = false, answer = "", citations = emptyList())
    }
    return try {
        val dto = jsonParser.decodeFromString<AskReplyDto>(json)
        dto.toModelReply()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        ModelReply(found = false, answer = "", citations = emptyList())
    }
}

internal fun Throwable.isNetworkError(): Boolean {
    if (this is IOException) return true
    val cause = this.cause
    if (cause != null && cause.isNetworkError()) return true
    val className = this::class.java.name
    return className.contains("Network", ignoreCase = true) ||
           className.contains("Connect", ignoreCase = true) ||
           className.contains("Timeout", ignoreCase = true) ||
           className.contains("Socket", ignoreCase = true)
}
