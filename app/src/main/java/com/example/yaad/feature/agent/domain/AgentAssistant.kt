package com.example.yaad.feature.agent.domain

data class AgentReply(
    val text: String?,
    val steps: List<ToolStep>,
    val sentCount: Int,
    val needsMoreSteps: Boolean
)

class AgentException(val retryable: Boolean) : Exception()

interface AgentAssistant {
    suspend fun ask(message: String, runner: ToolRunner): AgentReply
}
