package com.example.yaad.feature.agent.domain

import java.text.Normalizer
import java.util.Locale

object TaskTitles {
    private val noiseWords = setOf(
        "a", "an", "the", "to", "for", "of", "my", "me", "on", "in", "at",
        "and", "please", "this", "that", "it", "is", "be", "your", "our",
        "remind", "reminder", "remember", "task", "todo"
    )

    fun normalize(title: String): String {
        val nfkc = Normalizer.normalize(title, Normalizer.Form.NFKC)
        val lower = nfkc.lowercase(Locale.ROOT)
        val replaced = lower.replace(Regex("[^\\p{L}\\p{N}\\p{M}]+"), " ")
        val collapsed = replaced.replace(Regex("\\s+"), " ")
        return collapsed.trim()
    }

    fun tokens(title: String): Set<String> {
        val norm = normalize(title)
        if (norm.isEmpty()) return emptySet()
        val parts = norm.split(" ").filter { it.isNotBlank() }
        val result = mutableSetOf<String>()
        for (word in parts) {
            if (word in noiseWords) continue
            val stemmed = stem(word)
            if (stemmed.isNotEmpty() && stemmed !in noiseWords) {
                result.add(stemmed)
            }
        }
        return result
    }

    private fun stem(word: String): String {
        if (word.all { it.isDigit() }) {
            return word
        }
        if (word == "payments" || word == "payment" || word == "paying" || word == "paid") {
            return "pay"
        }
        if (word.length > 3 && word.endsWith('s') && !word.endsWith("ss")) {
            return word.substring(0, word.length - 1)
        }
        return word
    }
}
