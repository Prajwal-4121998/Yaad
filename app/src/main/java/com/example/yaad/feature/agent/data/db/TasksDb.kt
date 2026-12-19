package com.example.yaad.feature.agent.data.db

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(entities = [TaskEntity::class], version = 1, exportSchema = true)
abstract class TasksDb : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}
