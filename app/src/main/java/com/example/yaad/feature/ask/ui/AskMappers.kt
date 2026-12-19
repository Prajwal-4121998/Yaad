package com.example.yaad.feature.ask.ui

import androidx.annotation.StringRes
import com.example.yaad.R
import com.example.yaad.feature.ask.domain.Reason

@StringRes
fun Reason.toMessageRes(): Int = when (this) {
    Reason.NoCloseNote -> R.string.ask_not_in_notes_body_no_close
    Reason.ModelSaidNo -> R.string.ask_not_in_notes_body_said_no
    Reason.UnverifiedAnswer -> R.string.ask_not_in_notes_body_unverified
}
