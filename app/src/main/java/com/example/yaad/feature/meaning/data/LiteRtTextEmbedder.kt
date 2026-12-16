package com.example.yaad.feature.meaning.data

import android.content.Context
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.meaning.domain.EmbedPurpose
import com.example.yaad.feature.meaning.domain.EmbedResult
import com.example.yaad.feature.meaning.domain.TextEmbedder
import com.example.yaad.feature.meaning.domain.VectorMath
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.EmbeddingEngine
import com.google.ai.edge.litertlm.EmbeddingEngineConfig
import com.google.ai.edge.litertlm.InputData
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LiteRtTextEmbedder @Inject constructor(
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
    private val modelFileProvider: ModelFileProvider,
    @ApplicationContext private val context: Context
) : TextEmbedder {

    private var engine: EmbeddingEngine? = null
    private val mutex = Mutex()

    override suspend fun embed(
        text: String,
        purpose: EmbedPurpose,
        title: String
    ): EmbedResult = withContext(dispatcher) {
        mutex.withLock {
            try {
                val modelFile = modelFileProvider.modelFile
                if (!modelFile.exists()) {
                    return@withLock EmbedResult.ModelMissing(
                        folderPath = modelFileProvider.folderPath,
                        fileName = modelFileProvider.fileName
                    )
                }

                val currentEngine = engine ?: run {
                    val config = EmbeddingEngineConfig(
                        modelPath = modelFile.absolutePath,
                        backend = Backend.CPU(),
                        cacheDir = context.cacheDir.path
                    )
                    EmbeddingEngine(config).also { it.initialize() }.also { engine = it }
                }

                val formattedText = formatText(text, purpose, title)
                val inputData = InputData.Text(formattedText)
                val response = currentEngine.computeEmbeddingAsync(listOf(inputData))
                val rawVector = response.embedding
                val normalizedVector = VectorMath.normalize(rawVector)
                EmbedResult.Ready(normalizedVector)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                EmbedResult.Failed
            }
        }
    }

    private fun formatText(text: String, purpose: EmbedPurpose, title: String): String {
        val trimmedText = text.trim()
        return when (purpose) {
            EmbedPurpose.SIMILARITY -> "$PREFIX_SIMILARITY$trimmedText"
            EmbedPurpose.QUERY -> "$PREFIX_QUERY$trimmedText"
            EmbedPurpose.DOCUMENT -> {
                val titleOrNone = title.trim().ifEmpty { NONE }
                "title: $titleOrNone | text: $trimmedText"
            }
        }
    }

    companion object {
        private const val PREFIX_SIMILARITY = "task: sentence similarity | query: "
        private const val PREFIX_QUERY = "task: search result | query: "
        private const val NONE = "none"
    }
}
