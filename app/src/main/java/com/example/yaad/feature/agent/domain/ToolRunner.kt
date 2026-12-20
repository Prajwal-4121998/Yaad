package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

class ToolRunner(
    tools: List<AgentTool>,
    private val approve: suspend (AgentTool, ToolAction) -> ApprovalAnswer
) {
    private val toolsMap = tools.associateBy { it.spec.name }

    fun getAction(call: ToolCall): ToolAction {
        val tool = toolsMap[call.name] ?: throw ToolError("Unknown tool: ${call.name}")
        return tool.action(call.args)
    }

    fun changesThings(name: String): Boolean {
        val tool = toolsMap[name] ?: return false
        return tool.spec.changesThings
    }

    suspend fun run(call: ToolCall): RunResult {
        val tool = toolsMap[call.name]
        if (tool == null) {
            val json = buildJsonObject {
                put("error", JsonPrimitive("Unknown tool: ${call.name}"))
            }
            return RunResult(
                json = json,
                step = ToolStep(ToolStepKind.Unknown, ToolOutcome.Failed),
                sentCount = 0,
                id = call.id,
                name = call.name
            )
        }

        val stepKind = when (tool) {
            is SearchNotesTool -> ToolStepKind.SearchNotes
            is CreateTaskTool -> ToolStepKind.CreateTask
            is SetReminderTool -> ToolStepKind.SetReminder
            is ListTasksTool -> ToolStepKind.ListTasks
            is MakePlanTool -> ToolStepKind.MakePlan
            else -> ToolStepKind.Unknown
        }

        val action: ToolAction = try {
            tool.action(call.args)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ToolError) {
            val json = buildJsonObject {
                put("error", JsonPrimitive(e.message ?: "Tool error"))
            }
            return RunResult(
                json = json,
                step = ToolStep(stepKind, ToolOutcome.Failed),
                sentCount = 0,
                id = call.id,
                name = call.name
            )
        } catch (e: Exception) {
            val json = buildJsonObject {
                put("error", JsonPrimitive("The tool failed. Tell the user."))
            }
            return RunResult(
                json = json,
                step = ToolStep(stepKind, ToolOutcome.Failed),
                sentCount = 0,
                id = call.id,
                name = call.name
            )
        }

        if (tool.spec.changesThings) {
            val answer = approve(tool, action)
            when (answer) {
                ApprovalAnswer.Deny -> {
                    val json = buildJsonObject {
                        put("error", JsonPrimitive("The user said no. Don't try it again."))
                    }
                    return RunResult(
                        json = json,
                        step = ToolStep(stepKind, ToolOutcome.Denied),
                        sentCount = 0,
                        id = call.id,
                        name = call.name
                    )
                }
                ApprovalAnswer.NoNotifications -> {
                    val json = buildJsonObject {
                        put("error", JsonPrimitive("Notifications are turned off on this phone, so the reminder can't show. Tell the user to turn them on in settings."))
                    }
                    return RunResult(
                        json = json,
                        step = ToolStep(stepKind, ToolOutcome.Blocked),
                        sentCount = 0,
                        id = call.id,
                        name = call.name
                    )
                }
                ApprovalAnswer.Allow -> {
                    // proceed
                }
            }
        }

        return try {
            val result = tool.run(call.args)
            RunResult(
                json = result.json,
                step = ToolStep(stepKind, result.outcome),
                sentCount = result.sentCount,
                id = call.id,
                name = call.name
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: ToolError) {
            val json = buildJsonObject {
                put("error", JsonPrimitive(e.message ?: "Tool error"))
            }
            RunResult(
                json = json,
                step = ToolStep(stepKind, ToolOutcome.Failed),
                sentCount = 0,
                id = call.id,
                name = call.name
            )
        } catch (e: Exception) {
            val json = buildJsonObject {
                put("error", JsonPrimitive("The tool failed. Tell the user."))
            }
            RunResult(
                json = json,
                step = ToolStep(stepKind, ToolOutcome.Failed),
                sentCount = 0,
                id = call.id,
                name = call.name
            )
        }
    }
}
