package com.example.yaad.feature.talk.data

import android.content.Context
import com.example.yaad.R
import com.example.yaad.feature.agent.domain.StopReason
import com.example.yaad.feature.talk.domain.SpokenLines
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ResourceSpokenLines @Inject constructor(
    @ApplicationContext private val context: Context
) : SpokenLines {
    override fun changes(count: Int): String {
        return context.resources.getQuantityString(R.plurals.talk_changes, count, count)
    }

    override fun stopped(reason: StopReason): String {
        return when (reason) {
            StopReason.MaxSteps -> context.getString(R.string.talk_stop_max_steps)
            StopReason.TokenLimit -> context.getString(R.string.talk_stop_token_limit)
            StopReason.Stuck -> context.getString(R.string.talk_stop_stuck)
            StopReason.TooManyChanges -> context.getString(R.string.talk_stop_too_many_changes)
            StopReason.ModelUnavailable -> context.getString(R.string.talk_stop_model_unavailable)
        }
    }
}
