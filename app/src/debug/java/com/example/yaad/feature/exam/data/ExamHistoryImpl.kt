package com.example.yaad.feature.exam.data

import android.content.Context
import com.example.yaad.core.dispatchers.IoDispatcher
import com.example.yaad.feature.exam.domain.ExamHistory
import com.example.yaad.feature.exam.domain.RunRecord
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

@Singleton
class ExamHistoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ExamHistory {

    private val file: File
        get() = File(context.filesDir, "exam-history.jsonl")

    override suspend fun load(): List<RunRecord> = withContext(ioDispatcher) {
        if (!file.exists()) return@withContext emptyList()
        val records = mutableListOf<RunRecord>()
        file.forEachLine { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty()) {
                try {
                    val element = Json.parseToJsonElement(trimmed)
                    val obj = element as? JsonObject ?: return@forEachLine
                    val label = obj["label"]?.jsonPrimitive?.content ?: return@forEachLine
                    val time = obj["time"]?.jsonPrimitive?.longOrNull ?: return@forEachLine
                    val score = obj["score"]?.jsonPrimitive?.intOrNull ?: return@forEachLine
                    val total = obj["total"]?.jsonPrimitive?.intOrNull ?: return@forEachLine
                    val errors = obj["errors"]?.jsonPrimitive?.intOrNull ?: return@forEachLine
                    val passedIdsArray = obj["passedIds"] as? JsonArray ?: return@forEachLine
                    val passedIds = passedIdsArray.mapNotNull { it.jsonPrimitive.content }
                    val settings = obj["settings"]?.jsonPrimitive?.content ?: return@forEachLine

                    records.add(
                        RunRecord(
                            label = label,
                            time = time,
                            score = score,
                            total = total,
                            errors = errors,
                            passedIds = passedIds,
                            settings = settings
                        )
                    )
                } catch (_: Exception) {
                    // Skip unreadable lines
                }
            }
        }
        records
    }

    override suspend fun append(record: RunRecord): Unit = withContext(ioDispatcher) {
        val jsonObject = buildJsonObject {
            put("label", JsonPrimitive(record.label))
            put("time", JsonPrimitive(record.time))
            put("score", JsonPrimitive(record.score))
            put("total", JsonPrimitive(record.total))
            put("errors", JsonPrimitive(record.errors))
            put("passedIds", buildJsonArray {
                record.passedIds.forEach { add(JsonPrimitive(it)) }
            })
            put("settings", JsonPrimitive(record.settings))
        }
        file.parentFile?.mkdirs()
        file.appendText(jsonObject.toString() + "\n")
    }
}
