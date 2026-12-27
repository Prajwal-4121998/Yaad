package com.example.yaad.feature.agent.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class AgentRulesTest {

    @Test
    fun rulesContainRequiredPhrases() {
        val text = AgentRules.TEXT
        assertTrue(text.contains("oneDayBefore"))
        assertTrue(text.contains("do not guess"))
    }
}
