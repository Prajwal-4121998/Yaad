package com.example.yaad.feature.notes.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val kind: String,
    val title: String,
    val text: String,
    val date: String?,
    val amount: Double?,
    val todos: String,
    val photoPath: String?,
    val createdAt: Long
)
