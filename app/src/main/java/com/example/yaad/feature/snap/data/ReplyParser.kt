package com.example.yaad.feature.snap.data

import com.example.yaad.feature.snap.domain.PhotoReadException
import com.example.yaad.feature.snap.domain.PhotoReadFailure
import com.example.yaad.feature.snap.domain.RawPhotoReading
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import java.io.IOException

private val jsonParser = Json { ignoreUnknownKeys = true }

fun parseReply(json: String): RawPhotoReading {
    if (json.isBlank()) {
        throw PhotoReadException(PhotoReadFailure.UNKNOWN)
    }
    return try {
        val dto = jsonParser.decodeFromString<NoteReplyDto>(json)
        dto.toRaw()
    } catch (e: CancellationException) {
        throw e
    } catch (e: PhotoReadException) {
        throw e
    } catch (e: Exception) {
        throw PhotoReadException(PhotoReadFailure.UNKNOWN, e)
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
