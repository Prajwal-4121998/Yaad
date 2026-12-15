package com.example.yaad.feature.snap.data

import com.example.yaad.feature.snap.domain.RawPhotoReading
import kotlinx.serialization.Serializable

@Serializable
data class NoteReplyDto(
    val readable: Boolean,
    val kind: String = "other",
    val title: String = "",
    val text: String = "",
    val date: String? = null,
    val amount: Double? = null,
    val todos: List<String> = emptyList(),
    val unsure: List<String> = emptyList()
) {
    fun toRaw(): RawPhotoReading {
        return RawPhotoReading(
            readable = readable,
            kind = kind,
            title = title,
            text = text,
            date = date,
            amount = amount,
            todos = todos,
            unsure = unsure
        )
    }
}
