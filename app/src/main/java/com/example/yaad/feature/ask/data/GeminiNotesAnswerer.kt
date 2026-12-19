package com.example.yaad.feature.ask.data

import com.example.yaad.core.common.GeminiModels
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.ask.domain.AskException
import com.example.yaad.feature.ask.domain.AskSource
import com.example.yaad.feature.ask.domain.ModelReply
import com.example.yaad.feature.ask.domain.NotesAnswerer
import com.example.yaad.feature.ask.domain.buildPrompt
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class GeminiNotesAnswerer @Inject constructor(
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : NotesAnswerer {

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = GeminiModels.FLASH_LITE,
            generationConfig = generationConfig {
                temperature = 0f
                responseMimeType = "application/json"
                responseSchema = askReplySchema
            },
            systemInstruction = content { text(ASK_SYSTEM_INSTRUCTION) }
        )
    }

    override suspend fun answer(question: String, sources: List<AskSource>): ModelReply {
        return withContext(ioDispatcher) {
            val promptText = buildPrompt(question, sources)
            val promptContent = content { text(promptText) }
            val responseText = try {
                val response = model.generateContent(promptContent)
                response.text ?: ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: AskException) {
                throw e
            } catch (e: Throwable) {
                if (e.isNetworkError()) {
                    throw AskException(retryable = true, message = e.message, cause = e)
                } else {
                    throw AskException(retryable = false, message = e.message, cause = e)
                }
            }
            parseAskReply(responseText)
        }
    }
}
