package com.example.yaad.feature.snap.domain

class PhotoReadException(
    val reason: PhotoReadFailure,
    cause: Throwable? = null
) : Exception(cause)
