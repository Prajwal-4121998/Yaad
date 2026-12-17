package com.example.yaad.feature.search.domain

interface ProbeStore {
    suspend fun load(): List<Probe>
    suspend fun save(probes: List<Probe>)
}
