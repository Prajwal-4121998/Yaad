package com.example.yaad.feature.talk.data

import android.content.Context
import android.content.Context.MODE_PRIVATE
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.talk.domain.VoiceConsent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SharedPrefsVoiceConsent @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher
) : VoiceConsent {

    private val prefs by lazy {
        context.getSharedPreferences("talk_consent", MODE_PRIVATE)
    }

    override suspend fun isGiven(): Boolean = withContext(dispatcher) {
        prefs.getBoolean("consent", false)
    }

    override suspend fun give() = withContext(dispatcher) {
        prefs.edit().putBoolean("consent", true).apply()
    }
}
