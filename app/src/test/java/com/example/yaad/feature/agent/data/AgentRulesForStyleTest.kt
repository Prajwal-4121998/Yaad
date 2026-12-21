package com.example.yaad.feature.agent.data

import com.example.yaad.feature.agent.domain.AgentRules
import com.example.yaad.feature.agent.domain.AgentStyle
import com.example.yaad.feature.talk.domain.VoiceRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentRulesForStyleTest {

    @Test
    fun textReturnsExactAgentRules() {
        val result = rulesFor(AgentStyle.Text)
        assertEquals(AgentRules.TEXT, result)
    }

    @Test
    fun voiceContainsBothAgentAndVoiceRules() {
        val result = rulesFor(AgentStyle.Voice)
        assertTrue(result.contains(AgentRules.TEXT))
        assertTrue(result.contains(VoiceRules.TEXT))
    }
}
