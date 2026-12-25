package com.example.yaad.feature.exam.domain

fun normalizeText(text: String): String {
    return text.lowercase()
        .replace(',', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()
}

fun matchPattern(replyText: String, pattern: String): Boolean {
    val normReply = normalizeText(replyText)
    val normPattern = normalizeText(pattern)
    if (normPattern.isEmpty()) return true

    var startIndex = 0
    while (true) {
        val index = normReply.indexOf(normPattern, startIndex)
        if (index == -1) break
        val endIndex = index + normPattern.length

        var valid = true
        val startsWithDigit = normPattern.first().isDigit()
        val endsWithDigit = normPattern.last().isDigit()

        if (startsWithDigit && index > 0) {
            val prevChar = normReply[index - 1]
            if (prevChar.isDigit()) {
                valid = false
            }
        }
        if (endsWithDigit && endIndex < normReply.length) {
            val nextChar = normReply[endIndex]
            if (nextChar.isDigit()) {
                valid = false
            }
        }

        if (valid) return true
        startIndex = index + 1
    }
    return false
}

fun grade(case: ExamCase, reply: ExamReply): GradeResult {
    if (reply is ExamReply.Failed) {
        return GradeResult(GradeVerdict.ERROR, emptyList())
    }

    if (case.kind == Kind.NOT_IN_NOTES) {
        return when (reply) {
            is ExamReply.Refused -> GradeResult(GradeVerdict.PASS, emptyList())
            is ExamReply.Grounded -> GradeResult(GradeVerdict.ANSWERED_UNANSWERABLE, emptyList())
            is ExamReply.Failed -> GradeResult(GradeVerdict.ERROR, emptyList())
        }
    }

    // ANSWER or TRICKY
    return when (reply) {
        is ExamReply.Refused -> GradeResult(GradeVerdict.REFUSED_BUT_IN_NOTES, emptyList())
        is ExamReply.Failed -> GradeResult(GradeVerdict.ERROR, emptyList())
        is ExamReply.Grounded -> {
            if (case.cite != null) {
                val normCite = normalizeText(case.cite)
                val citedNormalized = reply.citedTitles.map { normalizeText(it) }
                if (normCite !in citedNormalized) {
                    return GradeResult(GradeVerdict.WRONG_CITATION, emptyList())
                }
            }

            val missing = mutableListOf<String>()
            for (requirement in case.mustSay) {
                val parts = requirement.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                for (part in parts) {
                    val alternatives = part.split('|').map { it.trim() }.filter { it.isNotEmpty() }
                    val matchedAny = alternatives.any { alt -> matchPattern(reply.text, alt) }
                    if (!matchedAny) {
                        missing.add(part)
                    }
                }
            }

            if (missing.isNotEmpty()) {
                GradeResult(GradeVerdict.MISSING_WORDS, missing)
            } else {
                GradeResult(GradeVerdict.PASS, emptyList())
            }
        }
    }
}
