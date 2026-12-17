package com.example.yaad.feature.search.domain

interface ChunkSettingsSource {
    fun current(): ChunkSettings
    fun update(settings: ChunkSettings)
}
