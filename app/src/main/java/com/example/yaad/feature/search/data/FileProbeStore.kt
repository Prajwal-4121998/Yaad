package com.example.yaad.feature.search.data

import android.content.Context
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.search.domain.Probe
import com.example.yaad.feature.search.domain.ProbeStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class FileProbeStore @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) : ProbeStore {

    private val file: File
        get() = File(context.filesDir, "probes.json")

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): List<Probe> = withContext(dispatcher) {
        try {
            val f = file
            if (!f.exists()) return@withContext emptyList()
            val text = f.readText()
            if (text.isBlank()) return@withContext emptyList()
            json.decodeFromString<List<Probe>>(text)
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun save(probes: List<Probe>) = withContext(dispatcher) {
        try {
            val text = json.encodeToString(probes)
            file.writeText(text)
        } catch (_: Exception) {
            // Ignore write failures
        }
    }
}
