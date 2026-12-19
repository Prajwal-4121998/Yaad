package com.example.yaad.feature.agent.data

import com.example.yaad.core.common.GeminiModels
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.agent.domain.AgentAssistant
import com.example.yaad.feature.agent.domain.AgentException
import com.example.yaad.feature.agent.domain.AgentReply
import com.example.yaad.feature.agent.domain.AgentTool
import com.example.yaad.feature.agent.domain.ToolCall
import com.example.yaad.feature.agent.domain.ToolRunner
import com.example.yaad.feature.agent.domain.ToolStep
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Part
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import java.io.IOException
import java.time.Clock
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class GeminiAgentAssistant(
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock,
    private val tools: List<AgentTool>,
    private val extraRules: String = ""
) : AgentAssistant {

    override suspend fun ask(message: String, runner: ToolRunner): AgentReply {
        return withContext(ioDispatcher) {
            try {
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

                val chat = model.startChat()
                val response1 = chat.sendMessage(message)

                val callParts1 = response1.functionCalls
                if (callParts1.isEmpty()) {
                    val replyText = response1.text?.takeIf { it.isNotBlank() }
                    return@withContext AgentReply(
                        text = replyText,
                        steps = emptyList(),
                        sentCount = 0,
                        needsMoreSteps = false
                    )
                }

                val steps = mutableListOf<ToolStep>()
                var totalSentCount = 0
                val responseParts = mutableListOf<Part>()

                for (callPart in callParts1) {
                    val toolCall = ToolCall(
                        name = callPart.name,
                        args = callPart.args,
                        id = callPart.id
                    )
                    val runResult = runner.run(toolCall)
                    steps.add(runResult.step)
                    totalSentCount += runResult.sentCount
                    responseParts.add(
                        FunctionResponsePart(
                            name = callPart.name,
                            response = runResult.json,
                            id = callPart.id
                        )
                    )
                }

                val responseContent = content("user") {
                    responseParts.forEach { part(it) }
                }

                val response2 = chat.sendMessage(responseContent)
                val callParts2 = response2.functionCalls
                val needsMoreSteps = callParts2.isNotEmpty()
                val finalReplyText = response2.text?.takeIf { it.isNotBlank() }

                AgentReply(
                    text = finalReplyText,
                    steps = steps,
                    sentCount = totalSentCount,
                    needsMoreSteps = needsMoreSteps
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: AgentException) {
                throw e
            } catch (e: Throwable) {
                if (e.isNetworkError()) {
                    throw AgentException(retryable = true)
                } else {
                    throw AgentException(retryable = false)
                }
            }
        }
    }
}

internal fun Throwable.isNetworkError(): Boolean {
    if (this is IOException) return true
    val cause = this.cause
    if (cause != null && cause.isNetworkError()) return true
    val className = this::class.java.name
    return className.contains("Network", ignoreCase = true) ||
           className.contains("Connect", ignoreCase = true) ||
           className.contains("Timeout", ignoreCase = true) ||
           className.contains("Socket", ignoreCase = true)
}
