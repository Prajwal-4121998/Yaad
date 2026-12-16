package com.example.yaad.feature.snap.domain

data class SizeResult(
    val maxSide: Int,
    val kb: Int,
    val imageTokens: Int?,
    val ms: Long,
    val readable: Boolean,
    val title: String,
    val text: String,
    val date: String?,
    val amount: Double?,
    val failed: Boolean
)
