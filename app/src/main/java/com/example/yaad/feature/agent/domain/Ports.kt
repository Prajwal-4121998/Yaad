package com.example.yaad.feature.agent.domain

import com.example.yaad.feature.ask.domain.AskSource
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZonedDateTime

data class FoundNotes(
    val sources: List<AskSource>
)

interface NoteFinder {
    suspend fun find(query: String): FoundNotes
}

data class TaskItem(
    val id: Long = 0,
    val title: String,
    val due: LocalDate?,
    val done: Boolean = false
)

interface TaskStore {
    suspend fun addIfNew(title: String, due: LocalDate?): Boolean
    fun all(): Flow<List<TaskItem>>
    suspend fun openTasks(): List<TaskItem>
    suspend fun setDone(id: Long, done: Boolean)
}

enum class ScheduleResult {
    Set,
    AlreadySet
}

interface ReminderScheduler {
    suspend fun schedule(at: ZonedDateTime, message: String): ScheduleResult
}

sealed interface AgentMessage {
    data class Goal(val text: String) : AgentMessage
    data class ToolResults(
        val results: List<ToolResult>,
        val promptText: String? = null,
        val noTools: Boolean = false
    ) : AgentMessage
}

data class Turn(
    val text: String?,
    val calls: List<ToolCall>,
    val tokens: Int
)

fun interface Brain {
    suspend fun send(message: AgentMessage): Turn
}

interface AgentFactory {
    fun create(gate: ApprovalGate, style: AgentStyle = AgentStyle.Text): Agent
}
