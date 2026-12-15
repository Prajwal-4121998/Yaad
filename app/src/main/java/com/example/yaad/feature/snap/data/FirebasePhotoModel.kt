package com.example.yaad.feature.snap.data

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ContentModality
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebasePhotoModel @Inject constructor() : PhotoModel {
    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0f
                responseMimeType = "application/json"
                responseSchema = noteReplySchema
            },
            systemInstruction = content { text(SYSTEM_INSTRUCTION) }
        )
    }

    override suspend fun generate(photo: Bitmap, userText: String): ModelReply {
        val prompt = content {
            image(photo)
            text(userText)
        }
        val response = model.generateContent(prompt)
        val text = response.text ?: ""
        val imageTokens = response.usageMetadata?.promptTokensDetails
            ?.firstOrNull { it.modality == ContentModality.IMAGE }
            ?.tokenCount
        return ModelReply(text = text, imageTokens = imageTokens)
    }
}
