package com.example.yaad.feature.search.domain

class FakeChunkSettingsSource(
    private var settings: ChunkSettings = ChunkSettings()
) : ChunkSettingsSource {
    override fun current(): ChunkSettings = settings
    override fun update(settings: ChunkSettings) {
        this.settings = settings
    }
}
