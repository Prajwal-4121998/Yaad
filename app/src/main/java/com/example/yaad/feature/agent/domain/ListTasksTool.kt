package com.example.yaad.feature.agent.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

class ListTasksTool(
    private val taskStore: TaskStore
) : AgentTool {
    override val spec = ToolSpec(
        name = "list_tasks",
        description = "List open tasks",
        params = emptyList(),
        changesThings = false,
        needsNotifications = false
    )

    override fun action(args: Map<String, JsonElement>): ToolAction {
        return ToolAction.ListTasks
    }

    override suspend fun run(args: Map<String, JsonElement>): ToolResult {
        val tasks = taskStore.openTasks()
        val json = buildJsonObject {
            put("tasks", JsonArray(tasks.map { task ->
                buildJsonObject {
                    put("title", JsonPrimitive(task.title))
                    if (task.due != null) {
                        put("due", JsonPrimitive(task.due.toString()))
                    }
                }
            }))
        }
        return ToolResult(
            json = json,
            outcome = ToolOutcome.Done,
            sentCount = 0
        )
    }
}
