package com.example.yaad.feature.agent.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonElement

class Agent(
    private val brain: Brain,
    private val runner: ToolRunner,
    private val maxSteps: Int = 8,
    private val maxTokens: Int = 40_000,
    private val maxChanges: Int = 6
) {
    fun run(goal: String): Flow<Step> = flow {
        val steps = mutableListOf<Step>()
        var currentMessage: AgentMessage = AgentMessage.Goal(goal)
        var changedCount = 0
        val callCounts = mutableMapOf<Pair<String, Map<String, JsonElement>>, Int>()

        for (stepIndex in 0 until maxSteps) {
            val turn = try {
                brain.send(currentMessage)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val stopped = Step.Stopped(StopReason.ModelUnavailable, steps.toList(), 0)
                steps.add(stopped)
                emit(stopped)
                return@flow
            }

            val tokens = turn.tokens
            if (tokens > maxTokens && turn.calls.isNotEmpty()) {
                val stopped = Step.Stopped(StopReason.TokenLimit, steps.toList(), tokens)
                steps.add(stopped)
                emit(stopped)
                return@flow
            }

            if (turn.calls.isEmpty()) {
                val answer = Step.Answer(turn.text, steps.toList(), tokens)
                steps.add(answer)
                emit(answer)
                return@flow
            }

            val toolResults = mutableListOf<ToolResult>()
            var realChangeOccurredInTurn = false

            for (call in turn.calls) {
                val callKey = Pair(call.name, call.args)
                val count = callCounts.getOrDefault(callKey, 0) + 1
                callCounts[callKey] = count
                if (count > 2) {
                    val stopped = Step.Stopped(StopReason.Stuck, steps.toList(), tokens)
                    steps.add(stopped)
                    emit(stopped)
                    return@flow
                }

                val action = try {
                    runner.getAction(call)
                } catch (e: Throwable) {
                    ToolAction.Search(call.name)
                }

                val callingStep = Step.Calling(action)
                steps.add(callingStep)
                emit(callingStep)

                if (changedCount >= maxChanges) {
                    val stopped = Step.Stopped(StopReason.TooManyChanges, steps.toList(), tokens)
                    steps.add(stopped)
                    emit(stopped)
                    return@flow
                }

                val runResult = runner.run(call)
                val changed = runResult.step.outcome == ToolOutcome.Done && runner.changesThings(call.name)

                if (changed) {
                    changedCount++
                    realChangeOccurredInTurn = true
                }

                val resultStep = Step.Result(action, runResult.step.outcome, changed)
                steps.add(resultStep)
                emit(resultStep)

                toolResults.add(
                    ToolResult(
                        json = runResult.json,
                        outcome = runResult.step.outcome,
                        sentCount = runResult.sentCount,
                        id = call.id,
                        name = call.name
                    )
                )
            }

            if (realChangeOccurredInTurn) {
                callCounts.clear()
            }

            currentMessage = AgentMessage.ToolResults(toolResults)
        }

        val stopped = Step.Stopped(StopReason.MaxSteps, steps.toList(), 0)
        steps.add(stopped)
        emit(stopped)
    }
}
