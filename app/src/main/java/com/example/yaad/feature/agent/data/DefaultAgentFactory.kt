package com.example.yaad.feature.agent.data

import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.agent.domain.Agent
import com.example.yaad.feature.agent.domain.AgentFactory
import com.example.yaad.feature.agent.domain.AgentRules
import com.example.yaad.feature.agent.domain.AgentStyle
import com.example.yaad.feature.agent.domain.ApprovalGate
import com.example.yaad.feature.agent.domain.CreateTaskTool
import com.example.yaad.feature.agent.domain.ListTasksTool
import com.example.yaad.feature.agent.domain.MakePlanTool
import com.example.yaad.feature.agent.domain.NoteFinder
import com.example.yaad.feature.agent.domain.ReminderScheduler
import com.example.yaad.feature.agent.domain.SearchNotesTool
import com.example.yaad.feature.agent.domain.SetReminderTool
import com.example.yaad.feature.agent.domain.TaskStore
import com.example.yaad.feature.agent.domain.ToolRunner
import com.example.yaad.feature.talk.domain.VoiceRules
import kotlinx.coroutines.CoroutineDispatcher
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

fun rulesFor(style: AgentStyle): String {
    return when (style) {
        AgentStyle.Text -> AgentRules.TEXT
        AgentStyle.Voice -> AgentRules.TEXT + "\n\n" + VoiceRules.TEXT
    }
}

@Singleton
class DefaultAgentFactory @Inject constructor(
    private val noteFinder: NoteFinder,
    private val taskStore: TaskStore,
    private val reminderScheduler: ReminderScheduler,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AgentFactory {

    override fun create(gate: ApprovalGate, style: AgentStyle): Agent {
        val tools = listOf(
            MakePlanTool(),
            SearchNotesTool(noteFinder, clock),
            ListTasksTool(taskStore),
            CreateTaskTool(taskStore),
            SetReminderTool(reminderScheduler, clock)
        )
        val runner = ToolRunner(tools) { tool, action ->
            gate.ask(action, tool.spec.needsNotifications)
        }
        val brain = GeminiAgentBrain(
            ioDispatcher = ioDispatcher,
            clock = clock,
            tools = tools,
            extraRules = rulesFor(style)
        )
        return Agent(brain = brain, runner = runner)
    }
}
