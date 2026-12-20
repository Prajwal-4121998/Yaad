package com.example.yaad.feature.agent.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

class MakePlanTool : AgentTool {
    override val spec = ToolSpec(
        name = "make_plan",
        description = "Make a plan with 2 to 5 steps",
        params = listOf(
            ToolParam("steps", "2 to 5 plan steps", required = true)
        ),
        changesThings = false,
        needsNotifications = false
    )

    override fun action(args: Map<String, JsonElement>): ToolAction {
        val stepsArg = args["steps"]
        val items = when (stepsArg) {
            is JsonPrimitive -> {
                stepsArg.content.split("\n", ",").map { it.trim() }.filter { it.isNotBlank() }
            }
            is JsonArray -> {
                stepsArg.mapNotNull { (it as? JsonPrimitive)?.content?.trim() }.filter { it.isNotBlank() }
            }
            else -> emptyList()
        }
        if (items.size !in 2..5) {
            throw ToolError("Plan must have 2 to 5 steps")
        }
        return ToolAction.ShowPlan(items)
    }

    override suspend fun run(args: Map<String, JsonElement>): ToolResult {
        val action = action(args) as ToolAction.ShowPlan
        val json = buildJsonObject {
            put("message", JsonPrimitive("Plan created with ${action.items.size} steps."))
        }
        return ToolResult(
            json = json,
            outcome = ToolOutcome.Done,
            sentCount = 0
        )
    }
}
