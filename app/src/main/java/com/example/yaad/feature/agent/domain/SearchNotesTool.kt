package com.example.yaad.feature.agent.domain

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

class SearchNotesTool(
    private val noteFinder: NoteFinder
) : AgentTool {
    override val spec = ToolSpec(
        name = "search_notes",
        description = "Search notes by query",
        params = listOf(
            ToolParam("query", "Search query", required = true)
        ),
        changesThings = false,
        needsNotifications = false
    )

    override fun action(args: Map<String, JsonElement>): ToolAction {
        val query = args.text("query")
        return ToolAction.Search(query)
    }

    override suspend fun run(args: Map<String, JsonElement>): ToolResult {
        val query = args.text("query")
        val found = noteFinder.find(query)
        val topSources = found.sources.take(5)
        val sentCount = topSources.size

        val json = if (topSources.isEmpty()) {
            buildJsonObject {
                put("message", JsonPrimitive("No matching notes."))
            }
        } else {
            buildJsonObject {
                put("count", JsonPrimitive(sentCount))
                put("message", JsonPrimitive("Found $sentCount matching notes."))
            }
        }

        return ToolResult(
            json = json,
            outcome = ToolOutcome.Done,
            sentCount = sentCount
        )
    }
}
