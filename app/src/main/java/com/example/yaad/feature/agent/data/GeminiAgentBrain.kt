package com.example.yaad.feature.agent.data

import com.example.yaad.core.common.GeminiModels
import com.example.yaad.feature.agent.domain.AgentMessage
import com.example.yaad.feature.agent.domain.AgentRules
import com.example.yaad.feature.agent.domain.AgentTool
import com.example.yaad.feature.agent.domain.Brain
import com.example.yaad.feature.agent.domain.ToolCall
import com.example.yaad.feature.agent.domain.Turn
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class GeminiAgentBrain(
    private val ioDispatcher: CoroutineDispatcher,
    clock: Clock,
    tools: List<AgentTool>,
    extraRules: String = AgentRules.TEXT
) : Brain {

    private val chat by lazy {
        val functionDeclarations = tools.map { tool ->
            val spec = tool.spec
            FunctionDeclaration(
                name = spec.name,
                description = spec.description,
                parameters = spec.params.associate { param ->
                    param.name to Schema.string(description = param.description)
                },
                optionalParameters = spec.params.filter { !it.required }.map { it.name }
            )
        }
        val modelTool = Tool.functionDeclarations(functionDeclarations)

        val formatter = DateTimeFormatter.ofPattern("EEEE, yyyy-MM-dd HH:mm z")
        val timeStr = ZonedDateTime.now(clock).format(formatter)
        val systemPrompt = buildString {
            append("Current time: ").append(timeStr).append("\n\n")
            append("1. Use available tools when needed to answer questions or fulfill requests.\n")
            append("2. Don't guess information about user's notes, tasks, or reminders without using tools.\n")
            append("3. If a tool fails or is denied by the user, report it clearly and do not attempt it again if denied.\n")
            append("4. Be concise and helpful in answers.")
            if (extraRules.isNotBlank()) {
                append("\n\n").append(extraRules)
            }
        }

        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = GeminiModels.FLASH_LITE,
            generationConfig = generationConfig {
                temperature = 0f
            },
            tools = listOf(modelTool),
            systemInstruction = content { text(systemPrompt) }
        )

        model.startChat()
    }

    override suspend fun send(message: AgentMessage): Turn = withContext(ioDispatcher) {
        try {
            val sdkContent = when (message) {
                is AgentMessage.Goal -> content("user") {
                    text(message.text)
                }
                is AgentMessage.ToolResults -> content("user") {
                    message.results.forEach { res ->
                        part(
                            FunctionResponsePart(
                                name = res.name ?: "",
                                response = res.json,
                                id = res.id
                            )
                        )
                    }
                }
            }

            val response = chat.sendMessage(sdkContent)
            val replyText = response.text?.takeIf { it.isNotBlank() }
            val calls = response.functionCalls.map { callPart ->
                ToolCall(
                    name = callPart.name,
                    args = callPart.args,
                    id = callPart.id
                )
            }
            val tokens = response.usageMetadata?.totalTokenCount ?: 0

            Turn(
                text = replyText,
                calls = calls,
                tokens = tokens
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            throw Exception("Model error")
        }
    }
}
