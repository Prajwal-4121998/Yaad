package com.example.yaad.feature.search.domain

import kotlin.math.min

fun chunkText(text: String, settings: ChunkSettings): List<String> {
    if (text.isBlank()) return emptyList()
    val maxChars = settings.maxChars
    val overlap = settings.overlap
    if (text.length <= maxChars) return listOf(text.trim())

    val chunks = mutableListOf<String>()
    var startIndex = 0
    val minCutRange = maxChars / 2

    while (startIndex < text.length) {
        if (text.length - startIndex <= maxChars) {
            val chunk = text.substring(startIndex).trim()
            if (chunk.isNotEmpty()) chunks.add(chunk)
            break
        }

        val endIndex = min(startIndex + maxChars, text.length)
        val minCut = startIndex + minCutRange

        var cutIndex = -1

        // 1. Paragraph break "\n\n"
        var p = text.lastIndexOf("\n\n", endIndex)
        if (p >= minCut && p < endIndex) {
            cutIndex = p + 2
        } else {
            // 2. Line break "\n"
            p = text.lastIndexOf('\n', endIndex)
            if (p >= minCut && p < endIndex) {
                cutIndex = p + 1
            } else {
                // 3. Sentence end (". " or "।")
                var sentEnd = -1
                for (i in endIndex - 1 downTo minCut) {
                    if (text[i] == '।' || (text[i] == '.' && i + 1 < text.length && text[i + 1] == ' ')) {
                        sentEnd = if (text[i] == '।' || text[i] == '.') i + 1 else i + 2
                        break
                    }
                }
                if (sentEnd >= minCut && sentEnd <= endIndex) {
                    cutIndex = sentEnd
                } else {
                    // 4. Space ' '
                    p = text.lastIndexOf(' ', endIndex)
                    if (p >= minCut && p < endIndex) {
                        cutIndex = p + 1
                    }
                }
            }
        }

        if (cutIndex <= startIndex) {
            cutIndex = endIndex
        }

        val chunkText = text.substring(startIndex, cutIndex).trim()
        if (chunkText.isNotEmpty()) {
            chunks.add(chunkText)
        }

        val targetStart = cutIndex - overlap
        if (targetStart <= startIndex) {
            startIndex = startIndex + 1
        } else {
            var wordStart = targetStart
            var found = false
            for (i in targetStart downTo startIndex + 1) {
                if (text[i - 1].isWhitespace() && !text[i].isWhitespace()) {
                    wordStart = i
                    found = true
                    break
                }
            }
            if (!found) {
                for (i in targetStart until cutIndex) {
                    if (text[i - 1].isWhitespace() && !text[i].isWhitespace()) {
                        wordStart = i
                        found = true
                        break
                    }
                }
            }
            if (!found) {
                wordStart = targetStart
            }
            if (wordStart <= startIndex) {
                startIndex = startIndex + 1
            } else {
                startIndex = wordStart
            }
        }
    }
    return chunks
}
