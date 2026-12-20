package com.example.yaad.feature.agent.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY CASE WHEN due IS NULL THEN 1 ELSE 0 END, due ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE done = 0 ORDER BY CASE WHEN due IS NULL THEN 1 ELSE 0 END, due ASC")
    suspend fun getOpenTasks(): List<TaskEntity>

    @Query("UPDATE tasks SET done = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean)

    @Query("SELECT COUNT(*) FROM tasks WHERE done = 0 AND LOWER(title) = LOWER(:title) AND ((due IS NULL AND :due IS NULL) OR (due = :due))")
    suspend fun countOpenMatching(title: String, due: String?): Int

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Transaction
    suspend fun addIfNew(title: String, due: String?): Boolean {
        if (countOpenMatching(title, due) > 0) {
            return false
        }
        insert(TaskEntity(title = title, due = due, done = false))
        return true
    }
}
