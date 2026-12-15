package com.example.yaad.feature.notes.data

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(entities = [NoteEntity::class], version = 1, exportSchema = true)
abstract class NoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
}
