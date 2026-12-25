package com.example.yaad.feature.exam.domain

data class Verdict(
    val reason: String,
    val faithful: Boolean,
    val answersIt: Boolean,
    val clear: Boolean
) {
    val passed: Boolean
        get() = faithful && answersIt && clear
}
