package com.example.yaad.feature.agent.domain

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.time.LocalDate

data class ToolParam(
    val name: String,
    val description: String,
    val required: Boolean
)

data class ToolSpec(
    val name: String,
    val description: String,
    val params: List<ToolParam>,
    val changesThings: Boolean,
    val needsNotifications: Boolean
)

data class ToolCall(
    val name: String,
    val args: Map<String, JsonElement>,
    val id: String? = null
)

sealed interface ToolAction {
    data class Search(val query: String) : ToolAction
    data class AddTask(val title: String, val due: LocalDate?) : ToolAction
    data class SetReminder(val message: String, val whenText: String) : ToolAction
    data class ShowPlan(val items: List<String>) : ToolAction
    data object ListTasks : ToolAction
}

enum class ApprovalAnswer {
    Allow,
    Deny,
    NoNotifications
}

enum class ToolOutcome {
    Done,
    AlreadyDone,
    Denied,
    Blocked,
    Failed
}

enum class ToolStepKind {
    SearchNotes,
    CreateTask,
    SetReminder,
    ListTasks,
    MakePlan,
    Unknown
}

data class ToolStep(
    val kind: ToolStepKind,
    val outcome: ToolOutcome
)

data class ToolResult(
    val json: JsonObject,
    val outcome: ToolOutcome = ToolOutcome.Done,
    val sentCount: Int = 0,
    val id: String? = null,
    val name: String? = null
)

data class RunResult(
    val json: JsonObject,
    val step: ToolStep,
    val sentCount: Int,
    val id: String? = null,
    val name: String? = null
)

class ToolError(
    message: String,
    val badTimeShape: String? = null
) : Exception(message)

fun Map<String, JsonElement>.textOrNull(key: String): String? {
    val element = this[key] ?: return null
    return (element as? JsonPrimitive)?.contentOrNull
}

fun Map<String, JsonElement>.text(key: String): String {
    return textOrNull(key) ?: throw ToolError("Missing required parameter: $key")
}
