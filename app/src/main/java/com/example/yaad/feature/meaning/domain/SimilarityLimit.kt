package com.example.yaad.feature.meaning.domain

const val SIMILARITY_LIMIT = 0.80f
// Measured on Day 16 in the Meaning lab, SIMILARITY prefix only. Lowest same 0.85, highest different 0.75. Not valid for QUERY/DOCUMENT scores. Topic only: negation and small detail changes still score high.
