package com.example.yaad.feature.talk.data.di

import com.example.yaad.feature.talk.data.ResourceSpokenLines
import com.example.yaad.feature.talk.data.SharedPrefsVoiceConsent
import com.example.yaad.feature.talk.data.TtsSpeaker
import com.example.yaad.feature.talk.domain.Speaker
import com.example.yaad.feature.talk.domain.SpokenLines
import com.example.yaad.feature.talk.domain.VoiceConsent
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TalkDataModule {

    @Binds
    @Singleton
    abstract fun bindSpeaker(impl: TtsSpeaker): Speaker

    @Binds
    @Singleton
    abstract fun bindVoiceConsent(impl: SharedPrefsVoiceConsent): VoiceConsent

    @Binds
    @Singleton
    abstract fun bindSpokenLines(impl: ResourceSpokenLines): SpokenLines
}
