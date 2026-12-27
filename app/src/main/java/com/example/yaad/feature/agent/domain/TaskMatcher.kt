package com.example.yaad.feature.agent.domain

import java.time.LocalDate

object TaskMatcher {
    const val SIMILARITY = 0.75f

    /*
     * Why different due dates mean different tasks:
     * A recurring task or monthly bill comes back in a different month/year, so tasks with different due dates are distinct tasks.
     *
     * Why numbers must match:
     * Specific amounts or numbers matter (e.g., "Pay rent 5000" vs "Pay rent 6000" are completely different financial obligations).
     */
    fun isSameTask(aTitle: String, aDue: LocalDate?, bTitle: String, bDue: LocalDate?): Boolean {
        if (aDue != bDue) return false

        val aNorm = TaskTitles.normalize(aTitle)
        val bNorm = TaskTitles.normalize(bTitle)
        val aTokens = TaskTitles.tokens(aTitle)
        val bTokens = TaskTitles.tokens(bTitle)

        val aNumbers = aTokens.filter { it.any(Char::isDigit) }.toSet()
        val bNumbers = bTokens.filter { it.any(Char::isDigit) }.toSet()
        if (aNumbers != bNumbers) return false

        if (aTokens.isEmpty() || bTokens.isEmpty()) {
            return aNorm == bNorm
        }

        val intersection = aTokens.intersect(bTokens).size
        val union = aTokens.union(bTokens).size
        if (union == 0) return aNorm == bNorm

        val similarity = intersection.toFloat() / union.toFloat()
        return similarity >= SIMILARITY
    }

    fun isSameTask(a: TaskItem, b: TaskItem): Boolean {
        return isSameTask(a.title, a.due, b.title, b.due)
    }

    fun findDuplicate(open: List<TaskItem>, title: String, due: LocalDate?): TaskItem? {
        val candidate = TaskItem(title = title, due = due)
        return open.find { existing -> isSameTask(existing, candidate) }
    }
}
