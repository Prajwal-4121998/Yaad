package com.example.yaad.feature.snap.ui

import androidx.annotation.StringRes
import com.example.yaad.R
import com.example.yaad.feature.snap.domain.PhotoReadFailure

@StringRes
fun PhotoReadFailure.toMessageResId(): Int = when (this) {
    PhotoReadFailure.NETWORK -> R.string.snap_error_network
    PhotoReadFailure.UNKNOWN -> R.string.snap_error_unknown
}
