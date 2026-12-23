package com.example.yaad.feature.exam.domain

interface ExamRunner {
    val settings: String
    suspend fun <T> withNotebook(block: suspend (ask: suspend (String) -> ExamReply) -> T): T
}

interface ExamHistory {
    suspend fun load(): List<RunRecord>
    suspend fun append(record: RunRecord)
}
