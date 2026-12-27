package com.example.yaad.feature.agent.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class SearchNotesTool(
    private val noteFinder: NoteFinder,
    private val clock: Clock
) : AgentTool {
    override val spec = ToolSpec(
        name = "search_notes",
        description = "Search notes by query (results include parsed dates)",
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
        val today = LocalDate.now(clock)

        val json = if (topSources.isEmpty()) {
            buildJsonObject {
                put("message", JsonPrimitive("No matching notes."))
            }
        } else {
            buildJsonObject {
                put("count", JsonPrimitive(sentCount))
                put("message", JsonPrimitive("Found $sentCount matching notes."))
                put("hits", JsonArray(topSources.map { source ->
                    buildJsonObject {
                        put("number", JsonPrimitive(source.number))
                        put("title", JsonPrimitive(source.note.title))
                        put("text", JsonPrimitive(source.text))
                        val fullBody = buildString {
                            append(source.note.title)
                            append("\n")
                            append(source.note.text)
                            for (todo in source.note.todos) {
                                append("\n")
                                append(todo)
                            }
                        }
                        val extracted = NoteDateExtractor.extract(fullBody, today)
                        if (extracted.isNotEmpty()) {
                            put("dates", JsonArray(extracted.map { item ->
                                buildJsonObject {
                                    put("date", JsonPrimitive(item.date.toString()))
                                    put("weekday", JsonPrimitive(item.date.format(DateTimeFormatter.ofPattern("EEE", Locale.US))))
                                    put("kind", JsonPrimitive(if (item.kind == DateKind.Due) "due" else "other"))
                                    put("oneDayBefore", JsonPrimitive(item.date.minusDays(1).toString()))
                                    put("ambiguous", JsonPrimitive(item.ambiguous))
                                    put("yearInferred", JsonPrimitive(item.yearInferred))
                                }
                            }))
                        }
                    }
                }))
            }
        }

        return ToolResult(
            json = json,
            outcome = ToolOutcome.Done,
            sentCount = sentCount
        )
    }
}
