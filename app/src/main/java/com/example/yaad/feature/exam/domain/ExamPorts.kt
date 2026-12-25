package com.example.yaad.feature.exam.domain

import kotlinx.coroutines.flow.StateFlow

interface ExamRunner {
    val settings: String
    suspend fun <T> withNotebook(block: suspend (ask: suspend (String) -> ExamReply) -> T): T
}

interface ExamHistory {
    suspend fun load(): List<RunRecord>
    suspend fun append(record: RunRecord)
}

interface ExamResultsHolder {
    val results: StateFlow<List<ExamResult>?>
    fun setResults(results: List<ExamResult>?)
}

