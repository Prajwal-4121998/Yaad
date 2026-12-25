package com.example.yaad.feature.exam.data

import com.example.yaad.feature.exam.domain.ExamResult
import com.example.yaad.feature.exam.domain.ExamResultsHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExamResultsHolderImpl @Inject constructor() : ExamResultsHolder {
    private val _results = MutableStateFlow<List<ExamResult>?>(null)
    override val results: StateFlow<List<ExamResult>?> = _results.asStateFlow()

    override fun setResults(results: List<ExamResult>?) {
        _results.value = results
    }
}
