package com.example.yaad.feature.snap.data

import com.google.firebase.ai.type.Schema

val noteReplySchema: Schema = Schema.obj(
    mapOf(
        "readable" to Schema.boolean(
            description = "false if the photo is too blurry or dark to read"
        ),
        "kind" to Schema.enumeration(
            values = listOf("bill", "invite", "whiteboard", "handwritten", "other")
        ),
        "title" to Schema.string(
            description = "A short title, under 8 words"
        ),
        "text" to Schema.string(
            description = "All the text in the photo, in its original language"
        ),
        "date" to Schema.string(
            description = "The main date as YYYY-MM-DD, or null",
            nullable = true
        ),
        "amount" to Schema.double(
            description = "The total to pay, or null",
            nullable = true
        ),
        "todos" to Schema.array(
            items = Schema.string(),
            description = "Things the reader must do. Empty if none"
        ),
        "unsure" to Schema.array(
            items = Schema.string(),
            description = "Words or numbers you could not read clearly"
        )
    )
)
