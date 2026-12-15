package com.example.yaad.testutil

import com.example.yaad.feature.snap.domain.PhotoReader
import com.example.yaad.feature.snap.domain.PhotoResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.yield

class FakePhotoReader : PhotoReader {
    private val _calledUris = mutableListOf<String>()
    val calledUris: List<String> = _calledUris

    var resultToReturn: PhotoResult? = null
    var exceptionToThrow: Throwable? = null
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun read(photoUri: String): PhotoResult {
        _calledUris.add(photoUri)
        gate?.let { it.await() }
        yield()
        exceptionToThrow?.let { throw it }
        return resultToReturn ?: PhotoResult.Unreadable
    }
}
