package com.example.yaad.feature.search.domain

import kotlinx.serialization.Serializable

@Serializable
data class Probe(
    val question: String,
    val noteId: Long
)
