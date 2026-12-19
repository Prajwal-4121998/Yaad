package com.example.yaad.feature.agent.domain

import kotlinx.serialization.json.JsonElement

interface AgentTool {
    val spec: ToolSpec
    fun action(args: Map<String, JsonElement>): ToolAction
    suspend fun run(args: Map<String, JsonElement>): ToolResult
}
