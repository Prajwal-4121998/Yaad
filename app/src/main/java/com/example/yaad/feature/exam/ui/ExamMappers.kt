package com.example.yaad.feature.exam.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.yaad.R
import com.example.yaad.feature.exam.domain.ExamResult
import com.example.yaad.feature.exam.domain.Kind
import com.example.yaad.feature.exam.domain.GradeVerdict

@Composable
fun Kind.toDisplayString(): String {
    return when (this) {
        Kind.ANSWER -> stringResource(R.string.exam_kind_answer)
        Kind.NOT_IN_NOTES -> stringResource(R.string.exam_kind_not_in_notes)
        Kind.TRICKY -> stringResource(R.string.exam_kind_tricky)
    }
}

@Composable
fun GradeVerdict.toDisplayString(): String {
    return when (this) {
        GradeVerdict.PASS -> stringResource(R.string.exam_verdict_pass)
        GradeVerdict.REFUSED_BUT_IN_NOTES -> stringResource(R.string.exam_verdict_refused_but_in_notes)
        GradeVerdict.ANSWERED_UNANSWERABLE -> stringResource(R.string.exam_verdict_answered_unanswerable)
        GradeVerdict.MISSING_WORDS -> stringResource(R.string.exam_verdict_missing_words)
        GradeVerdict.WRONG_CITATION -> stringResource(R.string.exam_verdict_wrong_citation)
        GradeVerdict.ERROR -> stringResource(R.string.exam_verdict_error)
    }
}

@Composable
fun ExamResult.toSummaryString(): String {
    return when (verdict) {
        GradeVerdict.MISSING_WORDS -> {
            if (case.cite != null) {
                stringResource(R.string.exam_missed_note_prefix, case.cite)
            } else if (missingWords.isNotEmpty()) {
                missingWords.joinToString(", ")
            } else {
                verdict.toDisplayString()
            }
        }
        else -> verdict.toDisplayString()
    }
}
