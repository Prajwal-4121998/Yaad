package com.example.yaad.feature.snap.domain

fun List<SizeResult>.baseline(): SizeResult? {
    return this.filter { !it.failed }.maxByOrNull { it.maxSide }
}

fun SizeResult.matches(baseline: SizeResult): Boolean {
    if (this.failed || baseline.failed) return false
    if (this.readable != baseline.readable) return false
    if (!this.title.trim().equals(baseline.title.trim(), ignoreCase = true)) return false
    if (this.date != baseline.date) return false
    if (this.amount != baseline.amount) return false
    val normalizedThis = this.text.replace(Regex("\\s+"), " ").trim()
    val normalizedBaseline = baseline.text.replace(Regex("\\s+"), " ").trim()
    return normalizedThis.equals(normalizedBaseline, ignoreCase = true)
}
