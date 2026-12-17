package com.example.yaad.feature.search.data

import com.example.yaad.feature.search.domain.ChunkSettings
import com.example.yaad.feature.search.domain.ChunkSettingsSource
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow

@Singleton
class InMemoryChunkSettingsSource @Inject constructor() : ChunkSettingsSource {
    private val settingsState = MutableStateFlow(ChunkSettings(maxChars = 600, overlap = 100))

    override fun current(): ChunkSettings = settingsState.value

    override fun update(settings: ChunkSettings) {
        settingsState.value = settings
    }
}
