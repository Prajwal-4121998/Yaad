package com.example.yaad.feature.agent.domain

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

class CreateTaskTool(
    private val taskStore: TaskStore
) : AgentTool {
    override val spec = ToolSpec(
        name = "create_task",
        description = "Create a task",
        params = listOf(
            ToolParam("title", "Task title", required = true),
            ToolParam("due", "Due date (YYYY-MM-DD)", required = false)
        ),
        changesThings = true,
        needsNotifications = false
    )

    override fun action(args: Map<String, JsonElement>): ToolAction {
        val title = args.text("title")
        val dueText = args.textOrNull("due")
        val due = dueText?.let {
            try {
                LocalDate.parse(it)
            } catch (e: DateTimeParseException) {
                throw ToolError("Invalid due date: $it")
            }
        }
        return ToolAction.AddTask(title, due)
    }

    override suspend fun run(args: Map<String, JsonElement>): ToolResult {
        val title = args.text("title").trim()
        if (title.isBlank()) {
            throw ToolError("Task title cannot be blank.")
        }
        val dueText = args.textOrNull("due")
        val due = dueText?.let {
            try {
                LocalDate.parse(it)
            } catch (e: DateTimeParseException) {
                throw ToolError("Invalid due date: $it")
            }
        }
        val added = taskStore.addIfNew(title, due)
        val outcome = if (added) ToolOutcome.Done else ToolOutcome.AlreadyDone
        val json = buildJsonObject {
            put("success", JsonPrimitive(added))
            put("message", JsonPrimitive(if (added) "Task created." else "Task already exists."))
        }
        return ToolResult(
            json = json,
            outcome = outcome,
            sentCount = 0
        )
    }
}
