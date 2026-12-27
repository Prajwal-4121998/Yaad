package com.example.yaad.feature.agent.domain

import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale

enum class DateKind {
    Due,
    Other
}

data class NoteDate(
    val date: LocalDate,
    val kind: DateKind,
    val ambiguous: Boolean,
    val yearInferred: Boolean
)

object NoteDateExtractor {

    private val monthMap = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12
    )

    private val dueKeywords = listOf("due", "pay by", "pay before", "last date", "payable by", "deadline")

    fun extract(text: String, today: LocalDate): List<NoteDate> {
        val prepared = prepareText(text)
        val matches = mutableListOf<ExtractedMatch>()

        fun addMatch(day: Int, month: Int, year: Int, start: Int, ambiguous: Boolean, yearInferred: Boolean) {
            val resolvedYear = if (year < 100) 2000 + year else year
            if (resolvedYear !in 2000..2100) return
            val candidate = try {
                LocalDate.of(resolvedYear, month, day)
            } catch (_: Exception) {
                return
            }

            val finalDate = if (yearInferred) {
                var inferred = LocalDate.of(today.year, month, day)
                if (inferred.isBefore(today)) {
                    inferred = LocalDate.of(today.year + 1, month, day)
                }
                inferred
            } else {
                candidate
            }

            val kind = determineKind(prepared, start)
            matches.add(ExtractedMatch(NoteDate(finalDate, kind, ambiguous, yearInferred), start))
        }

        // 1. yyyy-MM-dd
        val isoRegex = Regex("""\b(20\d{2})-(0?[1-9]|1[0-2])-(0?[1-9]|[12]\d|3[01])\b""")
        for (match in isoRegex.findAll(prepared)) {
            val year = match.groupValues[1].toInt()
            val month = match.groupValues[2].toInt()
            val day = match.groupValues[3].toInt()
            addMatch(day, month, year, match.range.first, ambiguous = false, yearInferred = false)
        }

        // 2. Numeric day-first: d-M-yyyy, d/M/yyyy, d.M.yyyy, d-M-yy, spaced d - M - yyyy
        val numericRegex = Regex("""\b(0?[1-9]|[12]\d|3[01])\s*([-/.])\s*(0?[1-9]|1[0-2])\s*\2\s*(20\d{2}|\d{2})\b""")
        for (match in numericRegex.findAll(prepared)) {
            val day = match.groupValues[1].toInt()
            val month = match.groupValues[3].toInt()
            val yearStr = match.groupValues[4]
            val year = yearStr.toInt()
            val ambiguous = (day <= 12 && month <= 12 && day != month)
            addMatch(day, month, year, match.range.first, ambiguous = ambiguous, yearInferred = false)
        }

        // 3. d MMM yyyy, d MMMM yyyy, d-MMM-yy, d-MMM-yyyy (e.g. 31 Dec 2026, 31-DEC-26)
        val dMmmYyyyRegex = Regex("""\b(0?[1-9]|[12]\d|3[01])\s*([-/.\s])\s*([A-Za-z]{3,9})\s*(?:\2|\s+)\s*(20\d{2}|\d{2})\b""")
        for (match in dMmmYyyyRegex.findAll(prepared)) {
            val day = match.groupValues[1].toInt()
            val monthStr = match.groupValues[3].lowercase()
            val month = monthMap[monthStr] ?: continue
            val year = match.groupValues[4].toInt()
            addMatch(day, month, year, match.range.first, ambiguous = false, yearInferred = false)
        }

        // 4. MMM d, yyyy and MMM d yyyy (e.g. Dec 31, 2026)
        val mmmDYyyyRegex = Regex("""\b([A-Za-z]{3,9})\s+(0?[1-9]|[12]\d|3[01])(?:,\s*|\s+)(20\d{2}|\d{2})\b""")
        for (match in mmmDYyyyRegex.findAll(prepared)) {
            val monthStr = match.groupValues[1].lowercase()
            val month = monthMap[monthStr] ?: continue
            val day = match.groupValues[2].toInt()
            val year = match.groupValues[3].toInt()
            addMatch(day, month, year, match.range.first, ambiguous = false, yearInferred = false)
        }

        // 5. d MMM and MMM d with no year (e.g. 31 Dec, Dec 31)
        val dMmmRegex = Regex("""\b(0?[1-9]|[12]\d|3[01])\s+([A-Za-z]{3,9})\b(?!\s+(?:20\d{2}|\d{2}))""")
        for (match in dMmmRegex.findAll(prepared)) {
            val day = match.groupValues[1].toInt()
            val monthStr = match.groupValues[2].lowercase()
            val month = monthMap[monthStr] ?: continue
            addMatch(day, month, today.year, match.range.first, ambiguous = false, yearInferred = true)
        }

        val mmmDRegex = Regex("""\b([A-Za-z]{3,9})\s+(0?[1-9]|[12]\d|3[01])\b(?!\s+(?:20\d{2}|\d{2}|,\s*20\d{2}))""")
        for (match in mmmDRegex.findAll(prepared)) {
            val monthStr = match.groupValues[1].lowercase()
            val month = monthMap[monthStr] ?: continue
            val day = match.groupValues[2].toInt()
            addMatch(day, month, today.year, match.range.first, ambiguous = false, yearInferred = true)
        }

        val uniqueByDate = mutableMapOf<LocalDate, ExtractedMatch>()
        for (m in matches) {
            val existing = uniqueByDate[m.noteDate.date]
            if (existing == null) {
                uniqueByDate[m.noteDate.date] = m
            } else {
                if (m.noteDate.kind == DateKind.Due && existing.noteDate.kind == DateKind.Other) {
                    uniqueByDate[m.noteDate.date] = m
                }
            }
        }

        return uniqueByDate.values
            .sortedWith(compareBy<ExtractedMatch> { if (it.noteDate.kind == DateKind.Due) 0 else 1 }
                .thenBy { it.startIndex })
            .map { it.noteDate }
            .take(5)
    }

    private fun prepareText(text: String): String {
        val nfkc = Normalizer.normalize(text, Normalizer.Form.NFKC)
        val sb = StringBuilder()
        for (c in nfkc) {
            if (c == '\u00A0' || (Character.isWhitespace(c) && c != ' ' && c != '\n' && c != '\r' && c != '\t')) {
                sb.append(' ')
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun determineKind(text: String, dateStartIndex: Int): DateKind {
        var lineStart = dateStartIndex
        while (lineStart > 0 && text[lineStart - 1] != '\n' && text[lineStart - 1] != '\r') {
            lineStart--
        }
        val prefix = text.substring(lineStart, dateStartIndex).lowercase()
        val window = prefix.takeLast(40)
        for (keyword in dueKeywords) {
            if (window.contains(keyword)) {
                return DateKind.Due
            }
        }
        return DateKind.Other
    }

    private data class ExtractedMatch(
        val noteDate: NoteDate,
        val startIndex: Int
    )
}
