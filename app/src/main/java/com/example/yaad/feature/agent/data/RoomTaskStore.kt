package com.example.yaad.feature.agent.data

import com.example.yaad.feature.agent.data.db.TaskDao
import com.example.yaad.feature.agent.domain.TaskItem
import com.example.yaad.feature.agent.domain.TaskStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomTaskStore @Inject constructor(
    private val taskDao: TaskDao
) : TaskStore {
    override suspend fun addIfNew(title: String, due: LocalDate?): Boolean {
        val dueString = due?.toString()
        return taskDao.addIfNew(title, dueString)
    }

    override fun all(): Flow<List<TaskItem>> {
        return taskDao.observeAll().map { list ->
            list.map { entity ->
                TaskItem(
                    id = entity.id,
                    title = entity.title,
                    due = entity.due?.let { LocalDate.parse(it) },
                    done = entity.done
                )
            }
        }
    }

    override suspend fun openTasks(): List<TaskItem> {
        return taskDao.getOpenTasks().map { entity ->
            TaskItem(
                id = entity.id,
                title = entity.title,
                due = entity.due?.let { LocalDate.parse(it) },
                done = entity.done
            )
        }
    }

    override suspend fun setDone(id: Long, done: Boolean) {
        taskDao.setDone(id, done)
    }
}
