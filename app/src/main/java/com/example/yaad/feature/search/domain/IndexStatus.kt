package com.example.yaad.feature.search.domain

import kotlinx.coroutines.flow.Flow

interface IndexStatus {
    val isIndexing: Flow<Boolean>
}
