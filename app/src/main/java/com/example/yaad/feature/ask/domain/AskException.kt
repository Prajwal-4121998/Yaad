package com.example.yaad.feature.ask.domain

class AskException(
    val retryable: Boolean,
    message: String? = null,
    cause: Throwable? = null
) : Exception(message, cause)
