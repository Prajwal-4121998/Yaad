package com.example.yaad.feature.notes.domain

enum class NoteKind {
    BILL,
    INVITE,
    WHITEBOARD,
    HANDWRITTEN,
    OTHER;

    companion object {
        fun fromWire(value: String): NoteKind {
            return entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) } ?: OTHER
        }
    }
}
