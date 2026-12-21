package com.example.yaad.feature.talk.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.talk.domain.SpeakResult
import com.example.yaad.feature.talk.domain.Speaker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class TtsSpeaker @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher
) : Speaker {

    private var tts: TextToSpeech? = null
    private var initStatus: Int? = null
    private var currentContinuation: kotlinx.coroutines.CancellableContinuation<SpeakResult>? = null

    private suspend fun getOrInitTts(): TextToSpeech? = withContext(dispatcher) {
        if (tts != null && initStatus == TextToSpeech.SUCCESS) return@withContext tts

        tts?.shutdown()

        val status = suspendCancellableCoroutine<Int> { cont ->
            val engine = TextToSpeech(context) { s ->
                if (cont.isActive) {
                    cont.resume(s)
                }
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    currentContinuation?.let {
                        if (it.isActive) it.resume(SpeakResult.Done)
                    }
                    currentContinuation = null
                }
                @Suppress("DEPRECATION")
                override fun onError(utteranceId: String?) {
                    currentContinuation?.let {
                        if (it.isActive) it.resume(SpeakResult.Unavailable)
                    }
                    currentContinuation = null
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    currentContinuation?.let {
                        if (it.isActive) it.resume(SpeakResult.Unavailable)
                    }
                    currentContinuation = null
                }
                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    currentContinuation?.let {
                        if (it.isActive) it.resume(SpeakResult.Interrupted)
                    }
                    currentContinuation = null
                }
            })
            tts = engine
            cont.invokeOnCancellation {
                engine.stop()
                engine.shutdown()
            }
        }
        initStatus = status
        if (status == TextToSpeech.SUCCESS) tts else null
    }

    override suspend fun speak(text: String): SpeakResult = withContext(dispatcher) {
        currentContinuation?.let {
            if (it.isActive) {
                it.resume(SpeakResult.Interrupted)
            }
        }
        currentContinuation = null

        val engine = getOrInitTts() ?: return@withContext SpeakResult.Unavailable

        val localeIn = Locale.forLanguageTag("en-IN")
        val langResult = engine.setLanguage(localeIn)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val defaultResult = engine.setLanguage(Locale.getDefault())
            if (defaultResult == TextToSpeech.LANG_MISSING_DATA || defaultResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                return@withContext SpeakResult.Unavailable
            }
        }

        val utteranceId = UUID.randomUUID().toString()

        try {
            suspendCancellableCoroutine<SpeakResult> { cont ->
                currentContinuation = cont
                val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                if (result == TextToSpeech.ERROR) {
                    if (cont.isActive) {
                        cont.resume(SpeakResult.Unavailable)
                    }
                    currentContinuation = null
                }
                cont.invokeOnCancellation {
                    engine.stop()
                    if (currentContinuation === cont) {
                        currentContinuation = null
                    }
                }
            }
        } catch (e: CancellationException) {
            engine.stop()
            currentContinuation = null
            throw e
        }
    }

    override fun stop() {
        tts?.stop()
        currentContinuation?.let {
            if (it.isActive) {
                it.resume(SpeakResult.Interrupted)
            }
        }
        currentContinuation = null
    }
}
